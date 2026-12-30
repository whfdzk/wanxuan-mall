package com.wanxuan.shop.order;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {
    /** 条件里再守一遍：退的件数加起来不能超过买的，退的钱不能超过付的 */
    @Update("""
            UPDATE order_item SET refunded_qty = refunded_qty + #{n}, refunded = refunded + #{amount}
            WHERE id = #{id} AND refunded_qty + #{n} <= quantity AND refunded + #{amount} <= pay_amount
            """)
    int refund(@Param("id") long id, @Param("n") int n, @Param("amount") int amount);
}
