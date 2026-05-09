package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student_detail")
/**
 * 学生补充信息表(student_detail)映射实体。存储联系方式、家庭信息、到校信息等学生自行填报的内容。
 */
public class StudentDetail {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private String phone;
    private String email;
    private String nation;
    private String politicalStatus;
    private String nativePlace;
    private String householdAddress;
    private String currentAddress;
    private String familyAddress;
    private String emergencyContactName;
    private String emergencyContactRelation;
    private String emergencyContactPhone;
    private LocalDateTime arrivalTime;
    private String arrivalStation;
    private String transportType;
    private Integer needPickup;
    private String healthNote;
    private Integer fillStatus;
    private LocalDateTime submitTime;
    private String remark;
    @Version
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
