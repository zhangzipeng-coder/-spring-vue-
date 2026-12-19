package com.shiguang.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shiguang.mall.entity.Entities;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface KbDocumentMapper extends BaseMapper<Entities.KbDocument> {
    @Select("SELECT * FROM kb_document WHERE id = #{id} FOR UPDATE")
    Entities.KbDocument selectForUpdate(@Param("id") Long id);
}
