package com.wanxuan.shop.price;

/** 要买的一种东西：哪个规格、单价、几件 */
public record PriceItem(long skuId, long productId, long categoryId, int price, int quantity) {
    public int origin() {
        return price * quantity;
    }
}
