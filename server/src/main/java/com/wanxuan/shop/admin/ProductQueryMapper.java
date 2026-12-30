package com.wanxuan.shop.admin;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 主数据（商品）查询用的 Mapper。
 * 这里把 MyBatis 的三种写法放齐了，和 ProductMapper 的 MyBatis-Plus 接口方式形成对照：
 * 1. 接口方式：ProductMapper extends BaseMapper<Product>，单表增删改查不用手写 SQL；
 * 2. 注解方式：本接口里的 @Select / @Update，SQL 直接写在注解上；
 * 3. XML 方式：search / count 写在 resources/mapper/ProductQueryMapper.xml 里，用 if、where、foreach 拼动态 SQL。
 */
@Mapper
public interface ProductQueryMapper {

    /** 类目维度的商品数、销量汇总，注解方式 */
    @Select("""
            SELECT category_id AS categoryId,
                   COUNT(*)    AS productCount,
                   COALESCE(SUM(sales), 0) AS sales,
                   COALESCE(MIN(min_price), 0) AS minPrice
            FROM product
            WHERE status = #{status}
            GROUP BY category_id
            ORDER BY productCount DESC
            """)
    List<CategoryStat> statsByCategory(@Param("status") String status);

    /** 一条 SQL 里按编号批量改上下架状态，注解里用 script 拼 foreach */
    @Update("""
            <script>
            UPDATE product
               SET status = #{status}, updated_at = NOW()
             WHERE id IN
             <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    int batchStatus(@Param("ids") List<Long> ids, @Param("status") String status);

    /** 多条件分页检索，SQL 在 XML 里 */
    List<ProductHit> search(@Param("q") ProductQuery q, @Param("offset") int offset, @Param("size") int size);

    /** 和 search 用同一套条件，只换 SELECT COUNT(*) */
    long count(@Param("q") ProductQuery q);
}
