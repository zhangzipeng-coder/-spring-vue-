package com.shiguang.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shiguang.mall.entity.Entities;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface AiMessageMapper extends BaseMapper<Entities.AiMessage> {
    @Select("""
            SELECT COUNT(DISTINCT m.session_id) FROM ai_message m
            JOIN ai_session s ON s.id = m.session_id
            WHERE m.role = 'USER' AND m.created_at >= #{start} AND m.created_at < #{end} AND s.deleted_at IS NULL
            """)
    long countAiSessionsInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
