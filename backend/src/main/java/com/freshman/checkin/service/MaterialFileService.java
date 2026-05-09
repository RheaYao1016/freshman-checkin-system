package com.freshman.checkin.service;

import com.freshman.checkin.vo.FileDownloadVO;
import org.springframework.web.multipart.MultipartFile;

public interface MaterialFileService {

    void uploadStudentMaterial(Long userId, Long studentMaterialId, MultipartFile file);

    void offlineSubmitStudentMaterial(Long userId, Long studentMaterialId);

    void withdrawStudentMaterial(Long userId, Long studentMaterialId);

    FileDownloadVO getStudentFile(Long userId, Long fileId);

    FileDownloadVO getAdminFile(Long fileId);

    FileDownloadVO getCounselorFile(Long userId, Long fileId);
}
