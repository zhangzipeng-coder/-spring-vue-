package com.shiguang.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shiguang.mall.entity.Entities;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface ProductMapper extends BaseMapper<Entities.Product> {

    @Select("""
            <script>
            SELECT p.id, p.name, p.subtitle, p.main_image AS mainImage, p.price, p.original_price AS originalPrice,
                   p.stock, p.category_id AS categoryId, c.name AS categoryName, p.sales_count AS salesCount,
                   p.rating_avg AS ratingAvg, p.review_count AS reviewCount
            FROM product p
            JOIN product_category c ON c.id = p.category_id AND c.deleted_at IS NULL AND c.status = 'ENABLED'
            JOIN product_category pc ON pc.id = c.parent_id AND pc.deleted_at IS NULL AND pc.status = 'ENABLED'
            WHERE p.deleted_at IS NULL AND p.status = 'ON_SALE'
              <if test="categoryIds != null and categoryIds.size() > 0">
                AND p.category_id IN
                <foreach collection="categoryIds" item="cid" open="(" separator="," close=")">#{cid}</foreach>
              </if>
              <if test="minPrice != null"> AND p.price &gt;= #{minPrice} </if>
              <if test="maxPrice != null"> AND p.price &lt;= #{maxPrice} </if>
              <if test="q != null and q != ''">
                <choose>
                  <when test="useFulltext"> AND MATCH(p.search_text) AGAINST(#{q} IN NATURAL LANGUAGE MODE) </when>
                  <otherwise> AND p.search_text LIKE CONCAT('%', #{q}, '%') </otherwise>
                </choose>
              </if>
            ORDER BY
              <choose>
                <when test="q != null and q != '' and useFulltext and sort == 'default'">
                  MATCH(p.search_text) AGAINST(#{q} IN NATURAL LANGUAGE MODE) DESC, p.sales_count DESC, p.id DESC
                </when>
                <when test="sort == 'price_asc'"> p.price ASC, p.id DESC </when>
                <when test="sort == 'price_desc'"> p.price DESC, p.id DESC </when>
                <when test="sort == 'newest'"> p.created_at DESC, p.id DESC </when>
                <when test="sort == 'rating'"> p.rating_avg DESC, p.review_count DESC, p.id DESC </when>
                <otherwise> p.sales_count DESC, p.id DESC </otherwise>
              </choose>
            </script>
            """)
    IPage<Map<String, Object>> searchPublic(Page<?> page,
                                            @Param("q") String q,
                                            @Param("useFulltext") boolean useFulltext,
                                            @Param("categoryIds") List<Long> categoryIds,
                                            @Param("minPrice") BigDecimal minPrice,
                                            @Param("maxPrice") BigDecimal maxPrice,
                                            @Param("sort") String sort);
}
