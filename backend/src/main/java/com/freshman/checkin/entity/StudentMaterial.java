package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student_material")
// KEYWORD: StudentMaterial 材料状态 submitMode三种模式(ONLINE/ONSITE/BOTH) materialStatus latestFileId @Version
/**
 * 学生材料状态表(student_material)映射实体。记录每位学生对每种材料的提交/审核状态，支持 ONLINE/ONSITE/BOTH 三种提交方式。
 */
public class StudentMaterial {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Long materialTypeId;
    private Integer requiredFlag;
    private String submitMode;
    private String materialStatus;
    private LocalDateTime submitTime;
    private LocalDateTime receiveTime;
    private Long receiverId;
    private Long latestFileId;
    private Long reviewerId;
    private LocalDateTime reviewTime;
    private String reviewComment;
    @Version
    private Integer version;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
