package com.freshman.checkin.service;

import com.freshman.checkin.common.PageResult;
import com.freshman.checkin.dto.CounselorStudentUpdateDTO;
import com.freshman.checkin.dto.CounselorStudentQueryDTO;
import com.freshman.checkin.dto.FinalCheckinDTO;
import com.freshman.checkin.dto.ItemIssueDTO;
import com.freshman.checkin.dto.MaterialReviewDTO;
import com.freshman.checkin.vo.AdminStudentListVO;
import com.freshman.checkin.vo.CounselorClassVO;
import com.freshman.checkin.vo.CounselorStatisticsVO;
import com.freshman.checkin.vo.StudentDetailVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

public interface CounselorBusinessService {

    List<CounselorClassVO> getCounselorClasses(Long userId);

    PageResult<AdminStudentListVO> getStudents(Long userId, CounselorStudentQueryDTO queryDTO);

    StudentDetailVO getStudentDetail(Long userId, Long studentId);

    List<StudentIssuedItemVO> getStudentIssuedItems(Long userId, Long studentId);

    CounselorStatisticsVO getStatistics(Long userId);

    void reviewMaterial(Long userId, Long studentMaterialId, MaterialReviewDTO dto, Long operatorId, String operatorName, String operatorRole);

    void restoreMaterial(Long userId, Long studentMaterialId, Long operatorId, String operatorName, String operatorRole);

    void confirmPay(Long userId, Long studentId, Long operatorId, String operatorName, String operatorRole);

    void confirmRegister(Long userId, Long studentId, Long operatorId, String operatorName, String operatorRole);

    void finalCheckin(Long userId, Long studentId, FinalCheckinDTO dto, Long operatorId, String operatorName, String operatorRole);

    void issueItem(Long userId, Long issueRecordId, ItemIssueDTO dto, Long operatorId, String operatorName, String operatorRole);

    void updateStudentProfile(Long userId, Long studentId, CounselorStudentUpdateDTO dto, Long operatorId, String operatorName, String operatorRole);

    void exportStudents(Long userId, CounselorStudentQueryDTO queryDTO, HttpServletResponse response);
}
