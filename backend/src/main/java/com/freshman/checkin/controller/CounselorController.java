package com.freshman.checkin.controller;

import com.freshman.checkin.common.PageResult;
import com.freshman.checkin.common.Result;
import com.freshman.checkin.dto.CounselorStudentUpdateDTO;
import com.freshman.checkin.dto.CounselorStudentQueryDTO;
import com.freshman.checkin.dto.FinalCheckinDTO;
import com.freshman.checkin.dto.ItemIssueDTO;
import com.freshman.checkin.dto.MaterialReviewDTO;
import com.freshman.checkin.service.CounselorBusinessService;
import com.freshman.checkin.service.MaterialFileService;
import com.freshman.checkin.util.CurrentUserUtil;
import com.freshman.checkin.vo.AdminStudentListVO;
import com.freshman.checkin.vo.CounselorClassVO;
import com.freshman.checkin.vo.FileDownloadVO;
import com.freshman.checkin.vo.CounselorStatisticsVO;
import com.freshman.checkin.vo.StudentDetailVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 辅导员端控制器。所有接口仅允许 COUNSELOR 角色访问(/api/counselor/**)。
 * 辅导员只能管理自己负责班级的学生。
 */
@RestController
@RequestMapping("/api/counselor")
public class CounselorController {

    private final CounselorBusinessService counselorBusinessService;
    private final MaterialFileService materialFileService;

    public CounselorController(CounselorBusinessService counselorBusinessService, MaterialFileService materialFileService) {
        this.counselorBusinessService = counselorBusinessService;
        this.materialFileService = materialFileService;
    }

    @GetMapping("/classes")
    public Result<List<CounselorClassVO>> classes(HttpServletRequest request) {
        return Result.success(counselorBusinessService.getCounselorClasses(CurrentUserUtil.getCurrentUserId(request)));
    }

    @GetMapping("/students")
    public Result<PageResult<AdminStudentListVO>> students(HttpServletRequest request, CounselorStudentQueryDTO queryDTO) {
        return Result.success(counselorBusinessService.getStudents(CurrentUserUtil.getCurrentUserId(request), queryDTO));
    }

    @GetMapping("/export/students")
    public void exportStudents(HttpServletRequest request, CounselorStudentQueryDTO queryDTO, HttpServletResponse response) {
        counselorBusinessService.exportStudents(CurrentUserUtil.getCurrentUserId(request), queryDTO, response);
    }

    @GetMapping("/students/{id}")
    public Result<StudentDetailVO> studentDetail(HttpServletRequest request, @PathVariable("id") Long id) {
        return Result.success(counselorBusinessService.getStudentDetail(CurrentUserUtil.getCurrentUserId(request), id));
    }

    @GetMapping("/students/{id}/issued-items")
    public Result<List<StudentIssuedItemVO>> issuedItems(HttpServletRequest request, @PathVariable("id") Long id) {
        return Result.success(counselorBusinessService.getStudentIssuedItems(CurrentUserUtil.getCurrentUserId(request), id));
    }

    @PutMapping("/students/{id}/profile")
    public Result<Void> updateStudentProfile(HttpServletRequest request,
                                             @PathVariable("id") Long id,
                                             @Validated @RequestBody CounselorStudentUpdateDTO dto) {
        counselorBusinessService.updateStudentProfile(CurrentUserUtil.getCurrentUserId(request), id, dto,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @GetMapping("/files/{fileId}/download")
    public void downloadFile(HttpServletRequest request, @PathVariable Long fileId, HttpServletResponse response) throws IOException {
        writeDownload(response, materialFileService.getCounselorFile(CurrentUserUtil.getCurrentUserId(request), fileId));
    }

    @GetMapping("/statistics")
    public Result<CounselorStatisticsVO> statistics(HttpServletRequest request) {
        return Result.success(counselorBusinessService.getStatistics(CurrentUserUtil.getCurrentUserId(request)));
    }

    @PutMapping("/materials/{studentMaterialId}/review")
    public Result<Void> reviewMaterial(HttpServletRequest request,
                                       @PathVariable Long studentMaterialId,
                                       @Validated @RequestBody MaterialReviewDTO dto) {
        counselorBusinessService.reviewMaterial(CurrentUserUtil.getCurrentUserId(request),
                studentMaterialId, dto,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/materials/{studentMaterialId}/restore")
    public Result<Void> restoreMaterial(HttpServletRequest request, @PathVariable Long studentMaterialId) {
        counselorBusinessService.restoreMaterial(CurrentUserUtil.getCurrentUserId(request),
                studentMaterialId,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/checkin/{studentId}/pay")
    public Result<Void> confirmPay(HttpServletRequest request, @PathVariable Long studentId) {
        counselorBusinessService.confirmPay(CurrentUserUtil.getCurrentUserId(request), studentId,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/checkin/{studentId}/register")
    public Result<Void> confirmRegister(HttpServletRequest request, @PathVariable Long studentId) {
        counselorBusinessService.confirmRegister(CurrentUserUtil.getCurrentUserId(request), studentId,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/checkin/{studentId}/final")
    public Result<Void> finalCheckin(HttpServletRequest request,
                                     @PathVariable Long studentId,
                                     @Validated @RequestBody FinalCheckinDTO dto) {
        counselorBusinessService.finalCheckin(CurrentUserUtil.getCurrentUserId(request), studentId, dto,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping({"/issued-items/{issueRecordId}", "/issued-items/{issueRecordId}/issue"})
    public Result<Void> issueItem(HttpServletRequest request,
                                  @PathVariable Long issueRecordId,
                                  @Validated @RequestBody ItemIssueDTO dto) {
        counselorBusinessService.issueItem(CurrentUserUtil.getCurrentUserId(request), issueRecordId, dto,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    private void writeDownload(HttpServletResponse response, FileDownloadVO downloadVO) throws IOException {
        response.setContentType(downloadVO.getMimeType());
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" +
                java.net.URLEncoder.encode(downloadVO.getOriginalName(), java.nio.charset.StandardCharsets.UTF_8.name()));
        java.nio.file.Files.copy(downloadVO.getFile().toPath(), response.getOutputStream());
        response.flushBuffer();
    }
}
