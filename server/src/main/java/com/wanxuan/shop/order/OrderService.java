package com.wanxuan.shop.order;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.address.AddressService;
import com.wanxuan.shop.cart.CartService;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Ids;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.common.Tx;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.coupon.CouponService;
import com.wanxuan.shop.coupon.UserCouponMapper;
import com.wanxuan.shop.price.Priced;
import com.wanxuan.shop.price.PriceService;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.StockService;
import com.wanxuan.shop.timeout.OrderDelayQueue;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 普通下单：扣库存、用券、写订单，一起成功或一起失败 */
@Service
@RequiredArgsConstructor
public class OrderService {
    private final AppProps props;
    private final PriceService prices;
    private final StockService stock;
    private final UserCouponMapper userCoupons;
    private final OrderMapper orders;
    private final OrderItemMapper items;
    private final OrderFlow flow;
    private final AddressService addresses;
    private final Categories categories;
    private final CartService cart;
    private final OrderDelayQueue delayQueue;
    private final JsonMapper json;
    private final TransactionTemplate tx;

    /** @param payAmount 用户在页面上看到的应付，后端重新算一遍，不一样就不下单 */
    public record CreateCmd(long userId, String requestId, List<PriceService.Want> items, Long userCouponId, long addressId,
                            String remark, boolean fromCart, Integer payAmount) {
    }

    public Order create(CreateCmd cmd) {
        String requestId = requestKey(cmd.userId(), cmd.requestId());
        Order old = findByRequest(requestId);
        if (old != null) return old;
        try {
            return createNew(cmd, requestId);
        } catch (DuplicateKeyException | BizException | PessimisticLockingFailureException e) {
            // 同一次点击几乎同时来了好几遍：第一遍已经成功，后面几遍会报“重复了”，也可能报“库存不够”“券用过了”。
            // 只要第一遍下单成功，就都把它那一单给用户；这一遍扣的库存已经跟着回滚了
            old = findByRequest(requestId);
            if (old != null) return old;
            throw e;
        }
    }

    /** 请求号前面加上用户编号再存。不然两个人碰巧用了一样的号，或者有人故意占掉别人的号，后来的人就下不了单 */
    private static String requestKey(long userId, String requestId) {
        return userId + "-" + requestId;
    }

    private Order createNew(CreateCmd cmd, String requestId) {
        // 只读的准备工作放在事务外面，库存那几行被锁住的时间越短越好
        List<PriceService.Goods> goods = prices.load(cmd.items());
        CouponService.Held coupon = prices.requireCoupon(cmd.userId(), cmd.userCouponId());
        Priced priced = prices.calculate(goods, coupon == null ? null : coupon.offer());
        if (coupon != null && priced.pay() >= prices.calculate(goods, null).pay()) throw new BizException("这张券用不上，去掉再下单");
        if (cmd.payAmount() != null && cmd.payAmount() != priced.pay()) {
            throw new BizException(3, "价格刚刚变了，请重新确认");
        }
        String receiver = addresses.receiver(cmd.userId(), cmd.addressId());
        return tx.execute(s -> save(cmd, requestId, goods, priced, receiver));
    }

    private Order save(CreateCmd cmd, String requestId, List<PriceService.Goods> goods, Priced priced, String receiver) {
        Order order = new Order();
        order.setOrderNo(Ids.next("G"));
        order.setRequestId(requestId);
        order.setUserId(cmd.userId());
        order.setType(Order.NORMAL);
        order.setOriginAmount(priced.origin());
        order.setDiscount(priced.discount());
        order.setPayAmount(priced.pay());
        order.setUserCouponId(cmd.userCouponId());
        order.setReceiver(receiver);
        order.setRemark(cmd.remark() == null ? "" : cmd.remark());
        insert(order, props.getHoldSeconds());
        items.insert(lines(order.getId(), goods, priced));

        // 都按规格编号从小到大扣，两个人买同样两件商品时，不会一个拿着 A 等 B、一个拿着 B 等 A
        goods.stream().sorted(Comparator.comparing(g -> g.sku().getId())).forEach(g ->
                stock.take(g.sku().getId(), g.quantity(), "下单", order.getOrderNo(), g.product().getTitle()));
        if (cmd.userCouponId() != null && userCoupons.use(cmd.userCouponId(), cmd.userId(), order.getId()) == 0) {
            throw new BizException("这张券刚刚在别处用掉了");
        }
        if (cmd.fromCart()) cart.removeSkus(cmd.userId(), cmd.items().stream().map(PriceService.Want::skuId).toList());
        return order;
    }

    /** 写订单头和第一条日志，提交以后再发到点关单的消息。秒杀下单也用它 */
    public void insert(Order order, int holdSeconds) {
        order.setStatus(OrderStatus.UNPAID);
        order.setRefunded(0);
        order.setCreatedAt(Times.now());
        order.setExpireAt(order.getCreatedAt().plusSeconds(holdSeconds));
        orders.insert(order);
        flow.log(order.getId(), "", OrderStatus.UNPAID.name(), "下单");
        Tx.afterCommit(() -> delayQueue.add(order));
    }

    private List<OrderItem> lines(long orderId, List<PriceService.Goods> goods, Priced priced) {
        List<OrderItem> list = new ArrayList<>();
        for (int i = 0; i < goods.size(); i++) {
            PriceService.Goods g = goods.get(i);
            Priced.Line line = priced.lines().get(i);
            OrderItem item = new OrderItem();
            item.setOrderId(orderId);
            item.setProductId(g.product().getId());
            item.setSkuId(g.sku().getId());
            item.setTitle(g.product().getTitle());
            item.setSpecText(g.sku().getSpecText());
            item.setColor(g.sku().getColor());
            item.setArt(categories.art(g.product().getCategoryId()));
            item.setPrice(g.sku().getPrice());
            item.setQuantity(g.quantity());
            item.setOrigin(line.item().origin());
            item.setDiscounts(json.writeValueAsString(line.cuts()));
            item.setPayAmount(line.pay());
            item.setRefundedQty(0);
            item.setRefunded(0);
            list.add(item);
        }
        // 按规格编号存。付款时要按这个顺序加销量，两单里商品先后相反的话会互相卡死
        list.sort(Comparator.comparing(OrderItem::getSkuId));
        return list;
    }

    /** @param requestId 存在订单里的那个，前面带着用户编号；秒杀单的是抢购凭证 */
    public Order findByRequest(String requestId) {
        return orders.selectOne(Wrappers.<Order>lambdaQuery().eq(Order::getRequestId, requestId));
    }
}
