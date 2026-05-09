package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("dorm_building")
public class DormBuilding {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String buildingCode;
    private String buildingName;
    private String campus;
    private String genderType;
    private Integer floorCount;
    private String managerName;
    private String managerPhone;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
