package com.freshman.checkin.service;

import com.freshman.checkin.common.PageResult;
import com.freshman.checkin.dto.AdminStudentQueryDTO;
import com.freshman.checkin.dto.FinalCheckinDTO;
import com.freshman.checkin.dto.ItemIssueDTO;
import com.freshman.checkin.dto.MaterialReviewDTO;
import com.freshman.checkin.vo.AdminStudentListVO;
import com.freshman.checkin.vo.StudentDetailVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import com.freshman.checkin.vo.StudentMaterialVO;

import java.util.List;

public interface AdminBusinessService {

    PageResult<AdminStudentListVO> getStudents(AdminStudentQueryDTO queryDTO);

    StudentDetailVO getStudentDetail(Long studentId);

    List<StudentMaterialVO> getStudentMaterials(Long studentId);

    void reviewMaterial(Long studentMaterialId, MaterialReviewDTO dto, Long operatorId, String operatorName, String operatorRole);

    void restoreMaterial(Long studentMaterialId, Long operatorId, String operatorName, String operatorRole);

    List<StudentIssuedItemVO> getStudentIssuedItems(Long studentId);

    void issueItem(Long issueRecordId, ItemIssueDTO dto, Long operatorId, String operatorName, String operatorRole);

    void confirmPay(Long studentId, Long operatorId, String operatorName, String operatorRole);

    void confirmRegister(Long studentId, Long operatorId, String operatorName, String operatorRole);

    void finalCheckin(Long studentId, FinalCheckinDTO dto, Long operatorId, String operatorName, String operatorRole);
}
