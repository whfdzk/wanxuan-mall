package com.wanxuan.shop.seckill;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SeckillRecordMapper extends BaseMapper<SeckillRecord> {
    @Select("SELECT user_id FROM seckill_record WHERE item_id = #{itemId}")
    List<Long> usersOf(long itemId);
}
