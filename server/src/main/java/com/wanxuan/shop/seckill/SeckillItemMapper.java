package com.wanxuan.shop.seckill;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SeckillItemMapper extends BaseMapper<SeckillItem> {
    /** 第一版：把程序里算好的数写回去，不管这中间别人是不是也减过 */
    @Update("UPDATE seckill_item SET stock = #{value} WHERE id = #{id}")
    int overwrite(@Param("id") long id, @Param("value") int value);

    /** 第二版：还有货才减，检查和扣减在同一条语句里 */
    @Update("UPDATE seckill_item SET stock = stock - 1 WHERE id = #{id} AND stock > 0")
    int takeOne(long id);

    @Update("UPDATE seckill_item SET stock = stock + 1 WHERE id = #{id}")
    int giveBackOne(long id);

    /** 收场和关单都要动这一行，先锁住再看，谁先谁后都不会算错 */
    @Select("SELECT * FROM seckill_item WHERE id = #{id} FOR UPDATE")
    SeckillItem lock(long id);

    @Update("UPDATE seckill_item SET stock = 0 WHERE id = #{id}")
    int clear(long id);
}
