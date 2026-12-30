package com.wanxuan.shop.product;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/** 付款以后加销量 */
@Mapper
public interface ProductSales {
    /** 一单里某个商品（或规格）卖了几件 */
    record Sold(long id, int quantity) {}

    /**
     * 先加商品，再加规格，各自都按编号从小到大一个个来。
     * 两单里有同样的几种商品、又同时付款时，大家拿锁的先后就一样，不会互相等着对方的锁。
     * 别改回一条多表 UPDATE：先锁哪一行由数据库自己挑，人一多就会卡死。
     */
    default void add(long orderId) {
        for (Sold s : productsOf(orderId)) addProduct(s.id(), s.quantity());
        for (Sold s : skusOf(orderId)) addSku(s.id(), s.quantity());
    }

    @Select("SELECT product_id AS id, SUM(quantity) AS quantity FROM order_item WHERE order_id = #{orderId} GROUP BY product_id ORDER BY product_id")
    List<Sold> productsOf(long orderId);

    @Select("SELECT sku_id AS id, SUM(quantity) AS quantity FROM order_item WHERE order_id = #{orderId} GROUP BY sku_id ORDER BY sku_id")
    List<Sold> skusOf(long orderId);

    @Update("UPDATE product SET sales = sales + #{n}, updated_at = updated_at WHERE id = #{id}")
    int addProduct(@Param("id") long id, @Param("n") int n);

    @Update("UPDATE sku SET sold = sold + #{n} WHERE id = #{id}")
    int addSku(@Param("id") long id, @Param("n") int n);
}
