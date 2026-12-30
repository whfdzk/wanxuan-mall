package com.wanxuan.shop.seckill;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SeckillEventMapper extends BaseMapper<SeckillEvent> {
    @Update("UPDATE seckill_event SET settled = 1 WHERE id = #{id} AND settled = 0")
    int markSettled(long id);
}
