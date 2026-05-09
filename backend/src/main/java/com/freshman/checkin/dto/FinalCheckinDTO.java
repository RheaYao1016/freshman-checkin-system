package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
/**
 * 最终报到请求参数。version 用于乐观锁校验(防止重复报到)，remark 为备注。
 */
public class FinalCheckinDTO {

    @NotNull(message = "version must not be null")
    private Integer version;
    private Boolean force;
    @Size(max = 255)
    private String remark;
}
