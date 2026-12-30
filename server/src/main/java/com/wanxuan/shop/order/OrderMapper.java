package com.wanxuan.shop.order;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {
    /**
     * 改状态都带着“原来是什么状态”。付款、取消、超时撞在一起时，数据库保证只有一个能影响到 1 行。
     * 每种状态对应的时间列一起写上。
     */
    @Update("""
            UPDATE orders SET status = #{to},
                paid_at    = IF(#{to} = 'PAID', #{now}, paid_at),
                shipped_at = IF(#{to} = 'SHIPPED', #{now}, shipped_at),
                done_at    = IF(#{to} = 'DONE', #{now}, done_at),
                closed_at  = IF(#{to} IN ('CLOSED', 'REFUNDED'), #{now}, closed_at),
                close_reason = IF(#{to} IN ('CLOSED', 'REFUNDED'), #{note}, close_reason)
            WHERE id = #{id} AND status = #{from}
            """)
    int move(@Param("id") long id, @Param("from") OrderStatus from, @Param("to") OrderStatus to,
             @Param("note") String note, @Param("now") LocalDateTime now);

    /** 超时关单第一、二版用的：不看现在是什么状态，直接改成已关闭。付款刚好在这之前成功，就会被它盖掉 */
    @Update("UPDATE orders SET status = 'CLOSED', close_reason = #{note}, closed_at = #{now} WHERE id = #{id}")
    int closeAnyway(@Param("id") long id, @Param("note") String note, @Param("now") LocalDateTime now);

    /** 退款时先锁住这一单，同一单的两次退款一个一个来 */
    @Select("SELECT * FROM orders WHERE id = #{id} FOR UPDATE")
    Order lock(long id);

    @Update("UPDATE orders SET refunded = refunded + #{amount} WHERE id = #{id} AND refunded + #{amount} <= pay_amount")
    int addRefunded(@Param("id") long id, @Param("amount") int amount);

    /** 第一版：整张表拿回来，在程序里一条条挑。订单越多越慢 */
    @Select("SELECT id, status, expire_at FROM orders")
    List<Order> scanAll();

    /** 第三版兜底：走 (status, expire_at) 索引，只碰真正过期的那几条 */
    @Select("SELECT id FROM orders WHERE status = 'UNPAID' AND expire_at < #{before} ORDER BY expire_at LIMIT 200")
    List<Long> findExpired(LocalDateTime before);
}
