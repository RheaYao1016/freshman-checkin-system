package com.freshman.checkin.vo;

import lombok.Data;

import java.util.List;

@Data
/**
 * 学生完整详情 VO。包含个人资料(StudentProfileVO)、分班信息(StudentAssignmentVO)、报到进度(StudentCheckinVO)、材料列表(StudentMaterialVO)、发放事项(StudentIssuedItemVO)五部分。
 */
public class StudentDetailVO {

    private StudentProfileVO profile;
    private StudentAssignmentVO assignment;
    private StudentCheckinVO checkin;
    private List<StudentMaterialVO> materials;
    private List<StudentIssuedItemVO> issuedItems;
}
