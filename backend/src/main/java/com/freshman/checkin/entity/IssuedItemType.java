package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("issued_item_type")
/**
 * 发放事项类型表(issued_item_type)映射实体。定义需要发放的物品类型。needIdentifier=1 表示需要录入编号。
 */
public class IssuedItemType {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String itemCode;
    private String itemName;
    private Integer defaultRequired;
    private Integer needIdentifier;
    private String description;
    private Integer sortOrder;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
