package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.Size;

@Data
/**
 * 发放事项请求参数。itemIdentifier: 发放编号，remark: 备注。
 */
public class ItemIssueDTO {

    @Size(max = 100)
    private String itemIdentifier;
    @Size(max = 255)
    private String remark;
}
