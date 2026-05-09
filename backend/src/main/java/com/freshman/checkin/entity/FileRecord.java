package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("file_record")
/**
 * 文件记录表(file_record)映射实体。存储上传文件的元信息和存储路径。
 */
public class FileRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Long studentMaterialId;
    private Long uploaderId;
    private String fileType;
    private String originalName;
    private String storedName;
    private String filePath;
    private Long fileSize;
    private String mimeType;
    private LocalDateTime uploadTime;
    private String reviewStatus;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
