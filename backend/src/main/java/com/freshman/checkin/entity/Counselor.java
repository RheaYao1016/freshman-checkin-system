package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("counselor")
public class Counselor {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String counselorNo;
    private String name;
    private String gender;
    private String phone;
    private String email;
    private Long collegeId;
    private String officeLocation;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
