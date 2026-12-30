package com.wanxuan.shop.pay;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Ids;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderFlow;
import com.wanxuan.shop.order.OrderItem;
import com.wanxuan.shop.order.OrderItemMapper;
import com.wanxuan.shop.order.OrderMapper;
import com.wanxuan.shop.order.OrderStatus;
import com.wanxuan.shop.product.ProductSales;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PayService {
    private final PaymentMapper payments;
    private final PaySigner signer;
    private final OrderMapper orders;
    private final OrderItemMapper items;
    private final OrderFlow flow;
    private final ProductSales sales;

    public record PayView(String payNo, String subject, int amount, LocalDateTime expireAt) {
    }

    public record PayResult(boolean success, String message) {
    }

    @Transactional
    public PayView create(long userId, long orderId) {
        // 锁住这一单再看有没有支付单。不锁的话连点两下会建出两张，用户两张都付了就收了两份钱
        Order order = orders.lock(orderId);
        if (order == null || order.getUserId() != userId) throw new BizException("没有这个订单");
        if (order.getStatus() != OrderStatus.UNPAID) throw new BizException("这个订单现在不用付款");
        // 退出去又回来付，用同一张支付单，不要每次都建新的
        Payment p = payments.selectOne(Wrappers.<Payment>lambdaQuery().eq(Payment::getOrderId, orderId)
                .eq(Payment::getStatus, "CREATED").last("LIMIT 1"));
        if (p == null) p = insert(order);
        return new PayView(p.getPayNo(), p.getSubject(), p.getAmount(), order.getExpireAt());
    }

    private Payment insert(Order order) {
        List<OrderItem> rows = items.selectList(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getOrderId, order.getId()));
        Payment p = new Payment();
        p.setPayNo(Ids.next("P"));
        p.setOrderId(order.getId());
        p.setUserId(order.getUserId());
        p.setSubject(rows.get(0).getTitle() + (rows.size() > 1 ? " 等 " + rows.size() + " 种" : ""));
        p.setAmount(order.getPayAmount());
        p.setRefunded(0);
        p.setStatus("CREATED");
        p.setCreatedAt(Times.now());
        payments.insert(p);
        return p;
    }

    /**
     * 渠道告诉我们钱收到了。同一个回调收到几遍，结果都一样。
     * 钱已经进来了，但订单刚好关掉、或者已经用另一张支付单付过了，就把这一笔原路退回去。
     */
    @Transactional
    public PayResult callback(String payNo, String channelNo, int amount, String sign) {
        if (!signer.matches(payNo, channelNo, amount, sign)) throw new BizException("签名不对");
        Payment p = find(payNo);
        if (p == null) throw new BizException("没有这张支付单");
        if (p.getAmount() != amount) throw new BizException("金额对不上");

        // 先锁订单再改支付单，和退款的先后顺序一样，两边撞上时不会互相卡死
        Order order = orders.lock(p.getOrderId());
        if (payments.markSuccess(payNo, channelNo, Times.now()) == 0) {
            // 只有“收到就退回”的那种支付单才写了 note
            String returned = find(payNo).getNote();
            return returned == null ? new PayResult(true, "已经付过了") : new PayResult(false, returned);
        }
        if (flow.move(p.getOrderId(), OrderStatus.UNPAID, OrderStatus.PAID, "付款成功")) {
            sales.add(p.getOrderId());
            return new PayResult(true, "付款成功");
        }
        String reason = order.getStatus() == OrderStatus.CLOSED ? "订单已经关闭，钱已原路退回" : "这个订单已经付过了，多付的这一笔已原路退回";
        payments.returnAll(payNo, reason);
        return new PayResult(false, reason);
    }

    Payment find(String payNo) {
        return payments.selectOne(Wrappers.<Payment>lambdaQuery().eq(Payment::getPayNo, payNo));
    }
}
