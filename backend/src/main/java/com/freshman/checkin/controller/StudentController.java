package com.freshman.checkin.controller;

import com.freshman.checkin.common.Result;
import com.freshman.checkin.dto.StudentProfileUpdateDTO;
import com.freshman.checkin.service.MaterialFileService;
import com.freshman.checkin.service.StudentPortalService;
import com.freshman.checkin.util.CurrentUserUtil;
import com.freshman.checkin.vo.FileDownloadVO;
import com.freshman.checkin.vo.StudentAssignmentVO;
import com.freshman.checkin.vo.StudentCheckinVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import com.freshman.checkin.vo.StudentMaterialVO;
import com.freshman.checkin.vo.StudentPaymentVO;
import com.freshman.checkin.vo.StudentProfileVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 学生端控制器。所有接口仅允许 STUDENT 角色访问(/api/student/**)。
 * 学生只能操作本人的数据（通过 JWT 中的 userId 关联）。
 */
@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final StudentPortalService studentPortalService;
    private final MaterialFileService materialFileService;

    public StudentController(StudentPortalService studentPortalService, MaterialFileService materialFileService) {
        this.studentPortalService = studentPortalService;
        this.materialFileService = materialFileService;
    }

    @GetMapping("/profile")
    public Result<StudentProfileVO> profile(HttpServletRequest request) {
        return Result.success(studentPortalService.getProfile(CurrentUserUtil.getCurrentUserId(request)));
    }

    @PutMapping("/profile")
    public Result<Void> updateProfile(HttpServletRequest request, @Validated @RequestBody StudentProfileUpdateDTO dto) {
        Long userId = CurrentUserUtil.getCurrentUserId(request);
        studentPortalService.updateProfile(userId, dto, userId);
        return Result.success(null);
    }

    @GetMapping("/assignment")
    public Result<StudentAssignmentVO> assignment(HttpServletRequest request) {
        return Result.success(studentPortalService.getAssignment(CurrentUserUtil.getCurrentUserId(request)));
    }

    @GetMapping("/checkin")
    public Result<StudentCheckinVO> checkin(HttpServletRequest request) {
        return Result.success(studentPortalService.getCheckin(CurrentUserUtil.getCurrentUserId(request)));
    }

    @GetMapping("/payment")
    public Result<StudentPaymentVO> payment(HttpServletRequest request) {
        return Result.success(studentPortalService.getPayment(CurrentUserUtil.getCurrentUserId(request)));
    }

    @PostMapping("/payment/submit")
    public Result<Void> submitPayment(HttpServletRequest request,
                                      @RequestParam("file") MultipartFile file,
                                      @RequestParam(value = "note", required = false) String note) {
        studentPortalService.submitPayment(CurrentUserUtil.getCurrentUserId(request), file, note);
        return Result.success(null);
    }

    @PutMapping("/payment/withdraw")
    public Result<Void> withdrawPayment(HttpServletRequest request) {
        studentPortalService.withdrawPayment(CurrentUserUtil.getCurrentUserId(request));
        return Result.success(null);
    }

    @GetMapping("/materials")
    public Result<List<StudentMaterialVO>> materials(HttpServletRequest request) {
        return Result.success(studentPortalService.getMaterials(CurrentUserUtil.getCurrentUserId(request)));
    }

    @PostMapping("/materials/{studentMaterialId}/upload")
    public Result<Void> uploadMaterial(HttpServletRequest request,
                                       @PathVariable Long studentMaterialId,
                                       @RequestParam("file") MultipartFile file) {
        materialFileService.uploadStudentMaterial(CurrentUserUtil.getCurrentUserId(request), studentMaterialId, file);
        return Result.success(null);
    }

    @PutMapping("/materials/{studentMaterialId}/offline-submit")
    public Result<Void> offlineSubmitMaterial(HttpServletRequest request, @PathVariable Long studentMaterialId) {
        materialFileService.offlineSubmitStudentMaterial(CurrentUserUtil.getCurrentUserId(request), studentMaterialId);
        return Result.success(null);
    }

    @PutMapping("/materials/{studentMaterialId}/withdraw")
    public Result<Void> withdrawMaterial(HttpServletRequest request, @PathVariable Long studentMaterialId) {
        materialFileService.withdrawStudentMaterial(CurrentUserUtil.getCurrentUserId(request), studentMaterialId);
        return Result.success(null);
    }

    @GetMapping("/files/{fileId}/download")
    public void downloadFile(HttpServletRequest request, @PathVariable Long fileId, HttpServletResponse response) throws IOException {
        writeDownload(response, materialFileService.getStudentFile(CurrentUserUtil.getCurrentUserId(request), fileId));
    }

    @GetMapping("/issued-items")
    public Result<List<StudentIssuedItemVO>> issuedItems(HttpServletRequest request) {
        return Result.success(studentPortalService.getIssuedItems(CurrentUserUtil.getCurrentUserId(request)));
    }

    private void writeDownload(HttpServletResponse response, FileDownloadVO downloadVO) throws IOException {
        response.setContentType(downloadVO.getMimeType());
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" +
                java.net.URLEncoder.encode(downloadVO.getOriginalName(), java.nio.charset.StandardCharsets.UTF_8.name()));
        java.nio.file.Files.copy(downloadVO.getFile().toPath(), response.getOutputStream());
        response.flushBuffer();
    }
}
