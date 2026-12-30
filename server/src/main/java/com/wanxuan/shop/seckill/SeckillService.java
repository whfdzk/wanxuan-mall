package com.wanxuan.shop.seckill;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderService;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SeckillService {
    private final AppProps props;
    private final SeckillEventMapper events;
    private final SeckillItemMapper items;
    private final SeckillRecordMapper records;
    private final SkuMapper skus;
    private final ProductMapper products;
    private final Categories categories;
    private final SeckillCache cache;
    private final OrderService orderService;
    private final Map<Integer, SeckillStrategy> byVersion;
    /** 商品属于哪一场、几点到几点。开抢时每个请求都要看，场次建好就不会改，放内存里 */
    private final Map<Long, SeckillEvent> eventOfItem = new ConcurrentHashMap<>();

    public SeckillService(AppProps props, SeckillEventMapper events, SeckillItemMapper items, SeckillRecordMapper records, SkuMapper skus,
                          ProductMapper products, Categories categories, SeckillCache cache, OrderService orderService,
                          List<SeckillStrategy> all) {
        this.props = props;
        this.events = events;
        this.items = items;
        this.records = records;
        this.skus = skus;
        this.products = products;
        this.categories = categories;
        this.cache = cache;
        this.orderService = orderService;
        this.byVersion = all.stream().collect(Collectors.toMap(SeckillStrategy::version, Function.identity()));
    }

    public record ItemView(long id, long productId, long skuId, String title, String specText, String art, String color, int price,
                           int originPrice, int total, int left, String mine, Long orderId) {
    }

    public record EventView(long id, String name, LocalDateTime startAt, LocalDateTime endAt, String state, List<ItemView> items) {
    }

    public SeckillResult buy(BuyCmd cmd) {
        SeckillEvent event = eventOfItem.computeIfAbsent(cmd.itemId(), id -> {
            SeckillItem item = items.selectById(id);
            return item == null ? null : events.selectById(item.getEventId());
        });
        if (event == null) throw new BizException("没有这个秒杀商品");
        String state = event.state(Times.now());
        if ("COMING".equals(state)) throw new BizException("还没开始");
        if ("ENDED".equals(state)) throw new BizException("这一场结束了");
        return byVersion.get(props.getSeckill().getVersion()).buy(cmd);
    }

    public SeckillResult result(long userId, String token) {
        if (!token.startsWith(userId + "-")) throw new BizException("没有这次抢购");
        SeckillResult r = cache.result(token);
        if (r != null) return r;
        // Redis 里查不到：过了半小时，或者 Redis 丢了数据。以数据库为准，不能让他一直排下去
        Order order = orderService.findByRequest(token);
        return order != null ? SeckillResult.done(token, order.getId()) : SeckillResult.failed(token, "这次没有抢到，请再抢一次");
    }

    /** 正在进行、快要开始、今天刚结束的。最多 6 场 */
    public List<EventView> list(Long userId) {
        List<SeckillEvent> rows = events.selectList(Wrappers.<SeckillEvent>lambdaQuery()
                .gt(SeckillEvent::getEndAt, LocalDate.now().atStartOfDay()).orderByAsc(SeckillEvent::getStartAt));
        List<SeckillEvent> ended = rows.stream().filter(e -> "ENDED".equals(e.state(Times.now()))).toList();
        List<SeckillEvent> rest = rows.stream().filter(e -> !"ENDED".equals(e.state(Times.now()))).limit(5).toList();
        // 结束的只留最后一场
        List<SeckillEvent> show = new java.util.ArrayList<>(ended.isEmpty() ? List.of() : List.of(ended.get(ended.size() - 1)));
        show.addAll(rest);
        return show.stream().map(e -> view(e, userId)).toList();
    }

    /** 首页用：正在抢的，没有就是最近要开始的 */
    public EventView current(Long userId) {
        return list(userId).stream().filter(e -> !"ENDED".equals(e.state()))
                .min(Comparator.comparing(EventView::startAt)).orElse(null);
    }

    public EventView view(SeckillEvent e, Long userId) {
        List<SeckillItem> rows = items.selectList(Wrappers.<SeckillItem>lambdaQuery().eq(SeckillItem::getEventId, e.getId()));
        List<ItemView> views = rows.isEmpty() ? List.of() : itemViews(rows, userId);
        return new EventView(e.getId(), e.getName(), e.getStartAt(), e.getEndAt(), e.state(Times.now()), views);
    }

    private List<ItemView> itemViews(List<SeckillItem> rows, Long userId) {
        Map<Long, Sku> skuById = skus.selectByIds(rows.stream().map(SeckillItem::getSkuId).toList()).stream().collect(Collectors.toMap(Sku::getId, s -> s));
        Map<Long, Product> productById = products.selectByIds(rows.stream().map(SeckillItem::getProductId).distinct().toList()).stream()
                .collect(Collectors.toMap(Product::getId, p -> p));
        Map<Long, Long> mine = userId == null ? Map.of() : records.selectList(Wrappers.<SeckillRecord>lambdaQuery()
                        .eq(SeckillRecord::getUserId, userId).in(SeckillRecord::getItemId, rows.stream().map(SeckillItem::getId).toList())).stream()
                .collect(Collectors.toMap(SeckillRecord::getItemId, SeckillRecord::getOrderId));
        return rows.stream().map(i -> {
            Sku s = skuById.get(i.getSkuId());
            Product p = productById.get(i.getProductId());
            return new ItemView(i.getId(), p.getId(), s.getId(), p.getTitle(), s.getSpecText(), categories.art(p.getCategoryId()), s.getColor(),
                    i.getPrice(), s.getPrice(), i.getTotal(), left(i), mineState(i.getId(), userId, mine), mine.get(i.getId()));
        }).toList();
    }

    /** 第三版显示 Redis 里的数，它比数据库先变 */
    private int left(SeckillItem item) {
        Integer cached = props.getSeckill().getVersion() == 3 ? cache.stock(item.getId()) : null;
        return Math.max(0, cached == null ? item.getStock() : cached);
    }

    private String mineState(long itemId, Long userId, Map<Long, Long> mine) {
        if (mine.containsKey(itemId)) return "BOUGHT";
        boolean queuing = userId != null && props.getSeckill().getVersion() == 3 && cache.bought(itemId, userId);
        return queuing ? "QUEUING" : "NONE";
    }
}
