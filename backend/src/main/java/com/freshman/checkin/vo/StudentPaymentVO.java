package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StudentPaymentVO {

    private Integer paymentSubmitted;
    private LocalDateTime paymentSubmittedTime;
    private Long paymentProofFileId;
    private String paymentProofFileName;
    private String paymentProofNote;
    private Integer paid;
    private LocalDateTime paidTime;
}
