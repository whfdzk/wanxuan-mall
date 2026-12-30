package com.wanxuan.shop.product;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SkuMapper extends BaseMapper<Sku> {
    /** 检查和扣减写在一条语句里，几个人同时买最后一件，只有一个能影响到 1 行 */
    @Update("UPDATE sku SET stock = stock - #{n} WHERE id = #{id} AND status = 'ON' AND stock >= #{n}")
    int take(@Param("id") long id, @Param("n") int n);

    @Update("UPDATE sku SET stock = stock + #{n} WHERE id = #{id}")
    int giveBack(@Param("id") long id, @Param("n") int n);

    @Update("UPDATE sku SET stock = stock + #{delta} WHERE id = #{id} AND stock + #{delta} >= 0")
    int adjust(@Param("id") long id, @Param("delta") int delta);

    @Update("UPDATE sku SET sold = sold + #{n} WHERE id = #{id}")
    int addSold(@Param("id") long id, @Param("n") int n);
}
