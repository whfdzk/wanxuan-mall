package com.wanxuan.shop.cart;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CartMapper extends BaseMapper<CartItem> {
    /** 已经在车里就加数量，一条语句做完，连点两下也不会变成两行 */
    @Insert("""
            INSERT INTO cart_item (user_id, sku_id, quantity) VALUES (#{userId}, #{skuId}, #{n})
            ON DUPLICATE KEY UPDATE quantity = LEAST(quantity + #{n}, 99), checked = 1
            """)
    int add(@Param("userId") long userId, @Param("skuId") long skuId, @Param("n") int n);
}
