package com.resbox.audit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.resbox.audit.entity.SafeWord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SafeWordMapper extends BaseMapper<SafeWord> {

    @Select("SELECT * FROM safe_word WHERE word_md5 = #{md5}")
    SafeWord selectByWord(String md5);
}
