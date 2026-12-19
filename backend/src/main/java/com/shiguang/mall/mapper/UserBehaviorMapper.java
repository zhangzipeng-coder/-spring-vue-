package com.shiguang.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shiguang.mall.entity.Entities;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserBehaviorMapper extends BaseMapper<Entities.UserBehavior> {
    @Insert("""
            <script>
            INSERT IGNORE INTO user_behavior
              (user_id, event_id, behavior_type, product_id, keyword, scene, request_id, position, dwell_ms, occurred_at)
            VALUES
            <foreach collection="list" item="b" separator=",">
              (#{b.userId}, #{b.eventId}, #{b.behaviorType}, #{b.productId}, #{b.keyword}, #{b.scene}, #{b.requestId}, #{b.position}, #{b.dwellMs}, #{b.occurredAt})
            </foreach>
            </script>
            """)
    int batchInsertIgnore(@Param("list") List<Entities.UserBehavior> list);
}
