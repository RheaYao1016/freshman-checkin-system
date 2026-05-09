package com.freshman.checkin.service;

import com.freshman.checkin.dto.StudentProfileUpdateDTO;
import com.freshman.checkin.vo.StudentAssignmentVO;
import com.freshman.checkin.vo.StudentCheckinVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import com.freshman.checkin.vo.StudentMaterialVO;
import com.freshman.checkin.vo.StudentPaymentVO;
import com.freshman.checkin.vo.StudentProfileVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface StudentPortalService {

    StudentProfileVO getProfile(Long userId);

    void updateProfile(Long userId, StudentProfileUpdateDTO dto, Long operatorId);

    StudentAssignmentVO getAssignment(Long userId);

    StudentCheckinVO getCheckin(Long userId);

    StudentPaymentVO getPayment(Long userId);

    void submitPayment(Long userId, MultipartFile file, String note);

    void withdrawPayment(Long userId);

    List<StudentMaterialVO> getMaterials(Long userId);

    List<StudentIssuedItemVO> getIssuedItems(Long userId);
}
