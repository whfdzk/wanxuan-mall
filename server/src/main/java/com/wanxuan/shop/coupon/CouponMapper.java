package com.wanxuan.shop.coupon;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CouponMapper extends BaseMapper<Coupon> {
    /** 和扣库存一样：没发完才加得上去 */
    @Update("UPDATE coupon SET claimed = claimed + 1 WHERE id = #{id} AND status = 'ON' AND claimed < total")
    int takeOne(long id);
}
