package com.shiguang.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shiguang.mall.entity.Entities;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface RecExposureMapper extends BaseMapper<Entities.RecExposure> {

    @Select("""
            SELECT COUNT(*) AS exposureCount,
                   COALESCE(SUM(CASE WHEN clicked_at IS NOT NULL THEN 1 ELSE 0 END), 0) AS clickedCount,
                   COALESCE(SUM(CASE WHEN ordered_at IS NOT NULL THEN 1 ELSE 0 END), 0) AS orderedCount
            FROM rec_exposure
            WHERE created_at >= #{start} AND created_at < #{end} AND viewed_at IS NOT NULL
            """)
    Map<String, Object> cohortTotals(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("""
            SELECT COUNT(*) FROM rec_exposure
            WHERE ordered_at >= #{start} AND ordered_at < #{end}
            """)
    long countAttributedOrders(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("""
            SELECT COUNT(DISTINCT product_id) FROM rec_exposure
            WHERE created_at >= #{start} AND created_at < #{end}
            """)
    long countReturnedDistinctProducts(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("""
            SELECT COALESCE(AVG(cnt), 0) FROM (
              SELECT COUNT(DISTINCT category_id) AS cnt FROM rec_exposure
              WHERE created_at >= #{start} AND created_at < #{end}
              GROUP BY request_id
            ) t
            """)
    Double diversity(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("""
            SELECT scene,
                   COUNT(*) AS exposureCount,
                   COALESCE(SUM(CASE WHEN clicked_at IS NOT NULL THEN 1 ELSE 0 END), 0) AS clickedCount,
                   COALESCE(SUM(CASE WHEN ordered_at IS NOT NULL THEN 1 ELSE 0 END), 0) AS orderedCount
            FROM rec_exposure
            WHERE created_at >= #{start} AND created_at < #{end} AND viewed_at IS NOT NULL
            GROUP BY scene ORDER BY scene
            """)
    List<Map<String, Object>> cohortByScene(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("""
            SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS d,
                   COUNT(*) AS exposureCount,
                   COALESCE(SUM(CASE WHEN clicked_at IS NOT NULL THEN 1 ELSE 0 END), 0) AS clickedCount
            FROM rec_exposure
            WHERE created_at >= #{start} AND created_at < #{end} AND viewed_at IS NOT NULL
            GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d')
            ORDER BY d
            """)
    List<Map<String, Object>> cohortTrend(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("""
            SELECT DATE_FORMAT(ordered_at, '%Y-%m-%d') AS d, COUNT(*) AS cnt
            FROM rec_exposure
            WHERE ordered_at >= #{start} AND ordered_at < #{end}
            GROUP BY DATE_FORMAT(ordered_at, '%Y-%m-%d')
            """)
    List<Map<String, Object>> attributedTrend(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
