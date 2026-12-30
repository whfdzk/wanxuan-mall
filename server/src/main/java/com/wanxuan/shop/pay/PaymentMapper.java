package com.wanxuan.shop.pay;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface PaymentMapper extends BaseMapper<Payment> {
    /** 渠道会把同一个回调发好几遍，只有第一遍能改成功 */
    @Update("""
            UPDATE payment SET status = 'SUCCESS', channel_no = #{channelNo}, paid_at = #{now}
            WHERE pay_no = #{payNo} AND status = 'CREATED'
            """)
    int markSuccess(@Param("payNo") String payNo, @Param("channelNo") String channelNo, @Param("now") LocalDateTime now);

    /** 刚收到就要整笔退回。按支付单号退，不能按订单号：同一单可能还有一张正常付过的 */
    @Update("""
            UPDATE payment SET status = 'REFUNDED', refunded = amount, note = #{note} WHERE pay_no = #{payNo} AND status = 'SUCCESS'
            """)
    int returnAll(@Param("payNo") String payNo, @Param("note") String note);

    /**
     * 用户退货。可以退好几次，加起来不能超过付的；退满了就变成“全退了”。
     * 退满以后还能退 0 元的：有的商品被优惠减到了 0 元，它也得能退。note 不为空的是当场退回的那种，不算在内。
     */
    @Update("""
            UPDATE payment SET status = IF(refunded + #{amount} >= amount, 'REFUNDED', status), refunded = refunded + #{amount}
            WHERE order_id = #{orderId} AND status IN ('SUCCESS', 'REFUNDED') AND note IS NULL AND refunded + #{amount} <= amount
            """)
    int addRefunded(@Param("orderId") long orderId, @Param("amount") int amount);
}
