package com.wanxuan.shop.order;

import com.wanxuan.shop.price.Priced;

import java.time.LocalDateTime;
import java.util.List;

public record OrderView(long id, String orderNo, String type, OrderStatus status, String statusText, int originAmount, int discount,
                        int payAmount, int refunded, String couponName, String receiver, String remark, String closeReason,
                        LocalDateTime expireAt, LocalDateTime createdAt, LocalDateTime paidAt, LocalDateTime shippedAt,
                        LocalDateTime doneAt, List<Item> items, List<Log> logs, String phone, List<RefundRow> refunds) {

    public record Item(long id, long productId, long skuId, String title, String specText, String color, String art, int price,
                       int quantity, int origin, List<Priced.Cut> discounts, int payAmount, int refundedQty, int refunded) {
    }

    public record Log(String from, String to, String note, LocalDateTime createdAt) {
    }

    public record RefundRow(String refundNo, int amount, Object detail, String operator, LocalDateTime createdAt) {
    }
}
