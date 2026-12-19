package com.shiguang.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shiguang.mall.entity.Entities;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface KbChunkMapper extends BaseMapper<Entities.KbChunk> {

    @Select("""
            SELECT c.id AS chunkId, c.document_id AS docId, c.version_id AS versionId, d.doc_type AS docType,
                   d.title AS title, c.content AS content, c.metadata AS metadata, c.embedding AS embedding,
                   c.embedding_dim AS embeddingDim, c.embedding_model AS embeddingModel
            FROM kb_chunk c
            JOIN kb_document d ON d.id = c.document_id
            JOIN kb_document_version v ON v.id = c.version_id
            WHERE d.deleted_at IS NULL AND d.status = 'PUBLISHED'
              AND d.active_version_id = v.id AND v.status = 'ACTIVE'
              AND c.embedding_model = #{embeddingModel} AND c.embedding_dim = 1024
            ORDER BY c.id
            """)
    List<Map<String, Object>> selectIndexableChunks(@Param("embeddingModel") String embeddingModel);

    @Select("""
            SELECT c.id AS chunkId, c.document_id AS docId, c.version_id AS versionId, c.content AS content,
                   c.metadata AS metadata, d.title AS title, d.doc_type AS docType,
                   MATCH(c.content) AGAINST(#{query} IN NATURAL LANGUAGE MODE) AS score
            FROM kb_chunk c
            JOIN kb_document d ON d.id = c.document_id
            JOIN kb_document_version v ON v.id = c.version_id
            WHERE d.deleted_at IS NULL AND d.status = 'PUBLISHED'
              AND d.active_version_id = v.id AND v.status = 'ACTIVE'
              AND MATCH(c.content) AGAINST(#{query} IN NATURAL LANGUAGE MODE)
            ORDER BY MATCH(c.content) AGAINST(#{query} IN NATURAL LANGUAGE MODE) DESC, c.id ASC
            LIMIT 20
            """)
    List<Map<String, Object>> keywordSearch(@Param("query") String query);
}
