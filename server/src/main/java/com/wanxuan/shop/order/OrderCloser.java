package com.wanxuan.shop.order;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.coupon.UserCouponMapper;
import com.wanxuan.shop.product.StockService;
import com.wanxuan.shop.seckill.SeckillReturn;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** 关掉没付款的订单，把库存和券还回去。有“不看状态”和“带着状态”两种关法 */
@Component
@RequiredArgsConstructor
public class OrderCloser {
    private final OrderMapper orders;
    private final OrderItemMapper items;
    private final OrderFlow flow;
    private final StockService stock;
    private final UserCouponMapper userCoupons;
    private final SeckillReturn seckillReturn;

    /** 第三版：只有现在还是“待付款”才关得掉。付款抢先了，这里什么都不做 */
    @Transactional
    public boolean closeIfUnpaid(long orderId, String reason) {
        if (!flow.move(orderId, OrderStatus.UNPAID, OrderStatus.CLOSED, reason)) return false;
        giveBack(orders.selectById(orderId));
        return true;
    }

    /**
     * 第一、二版：之前看到它没付款，就直接关掉。
     * 从“看到”到“关掉”之间用户可能刚好付了款，付过款的订单也被关了，货还放回去卖给别人。
     */
    @Transactional
    public void closeAnyway(long orderId, String reason) {
        orders.closeAnyway(orderId, reason, Times.now());
        giveBack(orders.selectById(orderId));
    }

    private void giveBack(Order order) {
        if (Order.SECKILL.equals(order.getType())) {
            seckillReturn.onClosed(order.getId(), order.getUserId());
            return;
        }
        List<OrderItem> list = items.selectList(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getOrderId, order.getId()));
        // 都按规格编号从小到大锁，几个订单同时关也不会互相卡死
        list.sort(Comparator.comparing(OrderItem::getSkuId));
        list.forEach(i -> stock.giveBack(i.getSkuId(), i.getQuantity(), "关单", order.getOrderNo()));
        if (order.getUserCouponId() != null) userCoupons.giveBack(order.getId());
    }
}
