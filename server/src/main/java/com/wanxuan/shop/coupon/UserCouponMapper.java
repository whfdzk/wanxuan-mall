package com.wanxuan.shop.coupon;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserCouponMapper extends BaseMapper<UserCoupon> {
    /** 两个页面同时用同一张券下单，只有一单能用上 */
    @Update("""
            UPDATE user_coupon SET status = 'USED', order_id = #{orderId}
            WHERE id = #{id} AND user_id = #{userId} AND status = 'UNUSED'
            """)
    int use(@Param("id") long id, @Param("userId") long userId, @Param("orderId") long orderId);

    @Update("UPDATE user_coupon SET status = 'UNUSED', order_id = NULL WHERE order_id = #{orderId} AND status = 'USED'")
    int giveBack(long orderId);
}
