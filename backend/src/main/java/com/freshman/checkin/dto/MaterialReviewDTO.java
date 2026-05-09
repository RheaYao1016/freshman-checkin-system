package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
/**
 * 材料审核请求参数。reviewStatus: APPROVED(通过)或REJECTED(驳回)。
 */
public class MaterialReviewDTO {

    @NotBlank(message = "reviewStatus must not be blank")
    private String reviewStatus;
    @Size(max = 255)
    private String reviewComment;
}
