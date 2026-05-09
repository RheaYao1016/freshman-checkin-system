package com.freshman.checkin.dto;

import lombok.Data;

@Data
public class UserQueryDTO {

    private String keyword;
    private String role;
    private Integer status;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}
