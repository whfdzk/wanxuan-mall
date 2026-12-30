package com.wanxuan.shop.order;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.coupon.CouponService;
import com.wanxuan.shop.price.Priced;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 把订单变成页面要的样子。
 * 【亮点 规格和价格】第一、二版不看下单时抄下来的那份，而是拿规格编号现查：店主改了价、改了名，老订单跟着变。
 * 第三版显示的是下单那一刻的快照。看 app.spec.version。
 */
@Component
@RequiredArgsConstructor
public class OrderViews {
    private final AppProps props;
    private final OrderItemMapper items;
    private final OrderLogMapper logs;
    private final RefundMapper refunds;
    private final ProductMapper products;
    private final SkuMapper skus;
    private final CouponService coupons;
    private final JsonMapper json;

    public List<OrderView> list(List<Order> orders, Map<Long, String> phones) {
        if (orders.isEmpty()) return List.of();
        Map<Long, List<OrderItem>> byOrder = items.selectList(Wrappers.<OrderItem>lambdaQuery()
                        .in(OrderItem::getOrderId, orders.stream().map(Order::getId).toList())).stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));
        return orders.stream().map(o -> view(o, byOrder.getOrDefault(o.getId(), List.of()), null, null, phones.get(o.getUserId()))).toList();
    }

    public OrderView detail(Order order, String phone, boolean withRefunds) {
        List<OrderItem> rows = items.selectList(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getOrderId, order.getId()));
        List<OrderView.Log> logRows = logs.selectList(Wrappers.<OrderLog>lambdaQuery().eq(OrderLog::getOrderId, order.getId())
                .orderByAsc(OrderLog::getId)).stream()
                .map(l -> new OrderView.Log(l.getFromStatus(), l.getToStatus(), l.getNote(), l.getCreatedAt())).toList();
        List<OrderView.RefundRow> refundRows = !withRefunds ? null : refunds.selectList(Wrappers.<Refund>lambdaQuery()
                .eq(Refund::getOrderId, order.getId()).orderByAsc(Refund::getId)).stream()
                .map(r -> new OrderView.RefundRow(r.getRefundNo(), r.getAmount(), json.readTree(r.getDetail()), r.getOperator(), r.getCreatedAt())).toList();
        return view(order, rows, logRows, refundRows, phone);
    }

    private OrderView view(Order o, List<OrderItem> rows, List<OrderView.Log> logRows, List<OrderView.RefundRow> refundRows, String phone) {
        String couponName = logRows == null ? null : coupons.nameOf(o.getUserCouponId());
        return new OrderView(o.getId(), o.getOrderNo(), o.getType(), o.getStatus(), o.getStatus().text, o.getOriginAmount(), o.getDiscount(),
                o.getPayAmount(), o.getRefunded(), couponName, o.getReceiver(), o.getRemark(), o.getCloseReason(), o.getExpireAt(),
                o.getCreatedAt(), o.getPaidAt(), o.getShippedAt(), o.getDoneAt(), rows.stream().map(this::item).toList(), logRows, phone, refundRows);
    }

    private OrderView.Item item(OrderItem i) {
        String title = i.getTitle(), specText = i.getSpecText();
        int price = i.getPrice();
        if (props.getSpec().getVersion() < 3) {
            Sku sku = skus.selectById(i.getSkuId());
            Product product = products.selectById(i.getProductId());
            title = product == null ? "商品已删除" : product.getTitle();
            specText = sku == null ? "" : sku.getSpecText();
            price = sku == null ? 0 : sku.getPrice();
        }
        List<Priced.Cut> cuts = json.readValue(i.getDiscounts(), new TypeReference<>() {
        });
        return new OrderView.Item(i.getId(), i.getProductId(), i.getSkuId(), title, specText, i.getColor(), i.getArt(), price,
                i.getQuantity(), price * i.getQuantity(), cuts, i.getPayAmount(), i.getRefundedQty(), i.getRefunded());
    }
}
