package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MaterialReviewHistoryVO {

    private String reviewStatus;
    private String reviewComment;
    private LocalDateTime reviewTime;
}
