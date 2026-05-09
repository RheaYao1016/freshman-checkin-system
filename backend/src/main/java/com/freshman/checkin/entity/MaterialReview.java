package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("material_review")
/**
 * 材料审核记录表(material_review)映射实体。记录每次材料审核的结果和时间。
 */
public class MaterialReview {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentMaterialId;
    private Long fileId;
    private Long studentId;
    private Long reviewerId;
    private String reviewStatus;
    private String reviewComment;
    private LocalDateTime reviewTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
