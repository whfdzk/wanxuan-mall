package com.wanxuan.shop.order;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** ORDER 是 SQL 的关键字，所以表名叫 orders */
@Data
@TableName("orders")
public class Order {
    public static final String NORMAL = "NORMAL", SECKILL = "SECKILL";
    private Long id;
    private String orderNo;
    private String requestId;
    private Long userId;
    private String type;
    private OrderStatus status;
    private Integer originAmount;
    private Integer discount;
    private Integer payAmount;
    private Integer refunded;
    private Long userCouponId;
    private String receiver;
    private String remark;
    private String closeReason;
    private LocalDateTime expireAt;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private LocalDateTime shippedAt;
    private LocalDateTime doneAt;
    private LocalDateTime closedAt;
}
