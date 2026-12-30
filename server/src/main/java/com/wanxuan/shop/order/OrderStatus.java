package com.wanxuan.shop.order;

import java.util.Map;
import java.util.Set;

/**
 * 订单只能走规定好的路。画成图就是：
 * 待付款 → 待发货 → 待收货 → 已完成；待付款也能 → 已关闭；付过款以后都能 → 已全部退款。
 * 已关闭、已全部退款是终点，再也出不来。
 */
public enum OrderStatus {
    UNPAID("待付款"), PAID("待发货"), SHIPPED("待收货"), DONE("已完成"), CLOSED("已关闭"), REFUNDED("已全部退款");

    private static final Map<OrderStatus, Set<OrderStatus>> NEXT = Map.of(
            UNPAID, Set.of(PAID, CLOSED),
            PAID, Set.of(SHIPPED, REFUNDED),
            SHIPPED, Set.of(DONE, REFUNDED),
            DONE, Set.of(REFUNDED),
            CLOSED, Set.of(),
            REFUNDED, Set.of());

    public final String text;

    OrderStatus(String text) {
        this.text = text;
    }

    public boolean canGo(OrderStatus to) {
        return NEXT.get(this).contains(to);
    }
}
