package com.wanxuan.shop.order;

import lombok.Data;

/** 订单里的一行。标题、规格、单价都是下单那一刻抄下来的 */
@Data
public class OrderItem {
    private Long id;
    private Long orderId;
    private Long productId;
    private Long skuId;
    private String title;
    private String specText;
    private String color;
    private String art;
    private Integer price;
    private Integer quantity;
    private Integer origin;
    private String discounts;
    private Integer payAmount;
    private Integer refundedQty;
    private Integer refunded;
}
