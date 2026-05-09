package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("student")
// KEYWORD: Student实体 @TableName student @Version乐观锁 @TableLogic逻辑删除 唯一约束(admissionNo/studentNo/idCard)
/**
 * 学生基础信息表(student)映射实体。每条记录通过 userId 关联到 sys_user。admissionNo(录取编号)是核心业务唯一标识。
 */
public class Student {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String admissionNo;
    private String studentNo;
    private String name;
    private String gender;
    private String idCard;
    private LocalDate birthDate;
    private Integer enrollmentYear;
    private Long collegeId;
    private Long majorId;
    private Long classId;
    private Long dormRoomId;
    private String admissionType;
    private String studentStatus;
    private Long sourceBatchId;
    private Integer status;
    private String remark;
    @Version
    // KEYWORD: @Version 乐观锁 version字段 防并发更新
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    // KEYWORD: @TableLogic 逻辑删除 deleted字段 软删除
    private Integer deleted;
}
