package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.Email;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;

@Data
public class CounselorStudentUpdateDTO {

    @Pattern(regexp = "(^$)|(^1\\d{10}$)", message = "手机号必须为 11 位手机号")
    private String phone;

    @Email
    @Size(max = 100)
    private String email;

    @Size(max = 255)
    private String currentAddress;

    @Size(max = 255)
    private String familyAddress;

    @Size(max = 50)
    private String emergencyContactName;

    @Size(max = 50)
    private String emergencyContactRelation;

    @Pattern(regexp = "(^$)|(^1\\d{10}$)", message = "紧急联系人电话必须为 11 位手机号")
    private String emergencyContactPhone;

    private LocalDateTime arrivalTime;

    @Size(max = 100)
    private String arrivalStation;

    @Size(max = 50)
    private String transportType;

    private Integer needPickup;

    @Size(max = 255)
    private String healthNote;

    @Size(max = 255)
    private String remark;

    @AssertTrue(message = "是否接站取值不合法")
    public boolean isNeedPickupValid() {
        return needPickup == null || needPickup == 0 || needPickup == 1;
    }

    @AssertTrue(message = "到校时间需在合理迎新周期内")
    public boolean isArrivalTimeValid() {
        if (arrivalTime == null) {
            return true;
        }
        LocalDateTime start = LocalDateTime.of(arrivalTime.getYear() - 1, 7, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(arrivalTime.getYear() + 1, 10, 31, 23, 59, 59);
        return !arrivalTime.isBefore(start) && !arrivalTime.isAfter(end);
    }
}
