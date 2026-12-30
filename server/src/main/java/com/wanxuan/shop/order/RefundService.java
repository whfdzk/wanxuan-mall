package com.wanxuan.shop.order;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Ids;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.pay.PaymentMapper;
import com.wanxuan.shop.price.OfferParser;
import com.wanxuan.shop.price.PriceEngines;
import com.wanxuan.shop.product.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 部分退款：选哪几件、退几件，就退那几件自己付的钱 */
@Service
@RequiredArgsConstructor
public class RefundService {
    private static final Set<OrderStatus> REFUNDABLE = Set.of(OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.DONE);
    private final OrderMapper orders;
    private final OrderItemMapper items;
    private final OrderFlow flow;
    private final PriceEngines engines;
    private final PaymentMapper payments;
    private final RefundMapper refunds;
    private final StockService stock;
    private final JsonMapper json;

    public record Want(long orderItemId, int quantity) {
    }

    public record Line(long orderItemId, int quantity, int amount, String detail) {
    }

    public record Result(int amount, List<Line> lines) {
    }

    public Result preview(Order order, List<Want> wants) {
        checkStatus(order);
        List<Line> lines = calculate(order.getId(), wants);
        return new Result(lines.stream().mapToInt(Line::amount).sum(), lines);
    }

    /** @param operator 用户 / 管理员 */
    @Transactional
    public Result refund(long orderId, List<Want> wants, String operator) {
        // 锁住以后再重新看状态、重新算，前面页面上看到的不作数
        Order order = orders.lock(orderId);
        checkStatus(order);
        List<Line> lines = calculate(orderId, wants);
        int amount = lines.stream().mapToInt(Line::amount).sum();
        for (Line line : lines) {
            if (items.refund(line.orderItemId(), line.quantity(), line.amount()) == 0) throw new BizException("退的件数超过了买的");
        }
        if (orders.addRefunded(orderId, amount) == 0) throw new BizException("退的钱超过了付的");
        if (payments.addRefunded(orderId, amount) == 0) throw new BizException("没有找到付款记录，退款没有进行");
        saveRefund(orderId, amount, lines, operator);
        if (order.getStatus() == OrderStatus.PAID) backToStock(order, lines);
        boolean all = itemsOf(orderId).stream().allMatch(i -> i.getRefundedQty().equals(i.getQuantity()));
        if (all) flow.move(orderId, order.getStatus(), OrderStatus.REFUNDED, "全部退款");
        else flow.log(orderId, order.getStatus().name(), order.getStatus().name(), "部分退款 " + OfferParser.yuan(amount) + " 元");
        return new Result(amount, lines);
    }

    private void checkStatus(Order order) {
        if (!REFUNDABLE.contains(order.getStatus())) throw new BizException("“" + order.getStatus().text + "”的订单不能退款");
    }

    private List<OrderItem> itemsOf(long orderId) {
        return items.selectList(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getOrderId, orderId));
    }

    private List<Line> calculate(long orderId, List<Want> wants) {
        if (wants == null || wants.isEmpty()) throw new BizException("还没有选要退的商品");
        Map<Long, OrderItem> byId = itemsOf(orderId).stream().collect(Collectors.toMap(OrderItem::getId, i -> i));
        Set<Long> seen = new HashSet<>();
        List<Line> lines = new ArrayList<>();
        for (Want want : wants) {
            OrderItem item = byId.get(want.orderItemId());
            if (item == null || !seen.add(want.orderItemId())) throw new BizException("要退的商品不对，刷新一下再看");
            int rest = item.getQuantity() - item.getRefundedQty();
            if (want.quantity() < 1 || want.quantity() > rest) throw new BizException("“" + item.getTitle() + "”最多还能退 " + rest + " 件");
            int amount = engines.current().refund(item.getPayAmount(), item.getQuantity(), item.getRefundedQty(), item.getRefunded(), want.quantity());
            lines.add(new Line(item.getId(), want.quantity(), amount, detail(item, want.quantity(), rest)));
        }
        return lines;
    }

    private String detail(OrderItem item, int n, int rest) {
        String text = "这一行 " + item.getQuantity() + " 件，优惠分摊后一共付了 " + OfferParser.yuan(item.getPayAmount()) + " 元";
        if (item.getRefundedQty() > 0) text += "，之前退过 " + item.getRefundedQty() + " 件、" + OfferParser.yuan(item.getRefunded()) + " 元";
        return text + (n == rest ? "；这次把剩下的全退完" : "；按件数算这次该退的");
    }

    /** 还没发货的，退了就放回去卖。发出去的货怎么寄回来，不在这个项目里 */
    private void backToStock(Order order, List<Line> lines) {
        Map<Long, OrderItem> byId = itemsOf(order.getId()).stream().collect(Collectors.toMap(OrderItem::getId, i -> i));
        lines.stream().sorted(Comparator.comparing(l -> byId.get(l.orderItemId()).getSkuId()))
                .forEach(l -> stock.giveBack(byId.get(l.orderItemId()).getSkuId(), l.quantity(), "退款", order.getOrderNo()));
    }

    private void saveRefund(long orderId, int amount, List<Line> lines, String operator) {
        Refund r = new Refund();
        r.setRefundNo(Ids.next("R"));
        r.setOrderId(orderId);
        r.setAmount(amount);
        r.setDetail(json.writeValueAsString(lines.stream().map(l -> Map.of("orderItemId", l.orderItemId(),
                "quantity", l.quantity(), "amount", l.amount())).toList()));
        r.setOperator(operator);
        r.setCreatedAt(Times.now());
        refunds.insert(r);
    }
}
