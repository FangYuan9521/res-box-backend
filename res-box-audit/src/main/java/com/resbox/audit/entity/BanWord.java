package com.resbox.audit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

@Data
public class BanWord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String word;
}
