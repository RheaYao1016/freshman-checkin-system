package com.freshman.checkin.controller;

import com.freshman.checkin.common.PageResult;
import com.freshman.checkin.common.Result;
import com.freshman.checkin.dto.AdminStudentCreateDTO;
import com.freshman.checkin.dto.AdminStudentProfileUpdateDTO;
import com.freshman.checkin.dto.AdminStudentQueryDTO;
import com.freshman.checkin.dto.AdminUserCreateDTO;
import com.freshman.checkin.dto.AdminUserUpdateDTO;
import com.freshman.checkin.dto.BaseDataQueryDTO;
import com.freshman.checkin.dto.ClassInfoQueryDTO;
import com.freshman.checkin.dto.ClassInfoSaveDTO;
import com.freshman.checkin.dto.CollegeSaveDTO;
import com.freshman.checkin.dto.DormRoomQueryDTO;
import com.freshman.checkin.dto.DormRoomSaveDTO;
import com.freshman.checkin.dto.FinalCheckinDTO;
import com.freshman.checkin.dto.ImportBatchQueryDTO;
import com.freshman.checkin.dto.IssuedItemTypeSaveDTO;
import com.freshman.checkin.dto.ItemIssueDTO;
import com.freshman.checkin.dto.MajorQueryDTO;
import com.freshman.checkin.dto.MajorSaveDTO;
import com.freshman.checkin.dto.MaterialReviewDTO;
import com.freshman.checkin.dto.MaterialTypeSaveDTO;
import com.freshman.checkin.dto.OperationLogQueryDTO;
import com.freshman.checkin.dto.UserQueryDTO;
import com.freshman.checkin.service.AdminBusinessService;
import com.freshman.checkin.service.AdminManagementService;
import com.freshman.checkin.service.MaterialFileService;
import com.freshman.checkin.service.StatisticsService;
import com.freshman.checkin.util.CurrentUserUtil;
import com.freshman.checkin.vo.AbnormalStudentVO;
import com.freshman.checkin.vo.AdminBaseOptionsVO;
import com.freshman.checkin.vo.AdminOverviewStatisticsVO;
import com.freshman.checkin.vo.AdminStudentListVO;
import com.freshman.checkin.vo.ClassInfoManageVO;
import com.freshman.checkin.vo.CollegeStatisticsVO;
import com.freshman.checkin.vo.DormRoomManageVO;
import com.freshman.checkin.vo.IssuedItemStatisticsVO;
import com.freshman.checkin.vo.FileDownloadVO;
import com.freshman.checkin.vo.ImportBatchResultVO;
import com.freshman.checkin.vo.ImportErrorDetailVO;
import com.freshman.checkin.vo.MajorManageVO;
import com.freshman.checkin.vo.MaterialStatisticsVO;
import com.freshman.checkin.vo.StudentDetailVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import com.freshman.checkin.vo.StudentMaterialVO;
import com.freshman.checkin.vo.UserManageVO;
import com.freshman.checkin.entity.ClassInfo;
import com.freshman.checkin.entity.College;
import com.freshman.checkin.entity.ImportBatch;
import com.freshman.checkin.entity.IssuedItemType;
import com.freshman.checkin.entity.MaterialType;
import com.freshman.checkin.entity.OperationLog;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@RestController
public class AdminController {

    private final AdminBusinessService adminBusinessService;
    private final AdminManagementService adminManagementService;
    private final MaterialFileService materialFileService;
    private final StatisticsService statisticsService;

    public AdminController(AdminBusinessService adminBusinessService,
                           AdminManagementService adminManagementService,
                           MaterialFileService materialFileService,
                           StatisticsService statisticsService) {
        this.adminBusinessService = adminBusinessService;
        this.adminManagementService = adminManagementService;
        this.materialFileService = materialFileService;
        this.statisticsService = statisticsService;
    }

    @GetMapping("/api/admin/students")
    public Result<PageResult<AdminStudentListVO>> students(AdminStudentQueryDTO queryDTO) {
        return Result.success(adminBusinessService.getStudents(queryDTO));
    }

    @GetMapping("/api/admin/students/{id}")
    public Result<StudentDetailVO> studentDetail(@PathVariable("id") Long id) {
        return Result.success(adminBusinessService.getStudentDetail(id));
    }

    @PostMapping("/api/admin/students")
    public Result<Long> createStudent(HttpServletRequest request, @Validated @RequestBody AdminStudentCreateDTO dto) {
        return Result.success(adminManagementService.createStudent(dto,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request)));
    }

    @PutMapping("/api/admin/students/{id}")
    public Result<Void> updateStudent(HttpServletRequest request,
                                      @PathVariable("id") Long id,
                                      @Validated @RequestBody AdminStudentProfileUpdateDTO dto) {
        adminManagementService.updateStudent(id, dto,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/api/admin/students/{id}/enable")
    public Result<Void> enableStudent(HttpServletRequest request, @PathVariable("id") Long id) {
        adminManagementService.enableStudent(id,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/api/admin/students/{id}/disable")
    public Result<Void> disableStudent(HttpServletRequest request, @PathVariable("id") Long id) {
        adminManagementService.disableStudent(id,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @GetMapping("/api/admin/students/{id}/materials")
    public Result<List<StudentMaterialVO>> materials(@PathVariable("id") Long id) {
        return Result.success(adminBusinessService.getStudentMaterials(id));
    }

    @GetMapping("/api/admin/files/{fileId}/download")
    public void downloadFile(@PathVariable Long fileId, HttpServletResponse response) throws IOException {
        writeDownload(response, materialFileService.getAdminFile(fileId));
    }

    @PutMapping("/api/admin/materials/{studentMaterialId}/review")
    public Result<Void> reviewMaterial(HttpServletRequest request,
                                       @PathVariable Long studentMaterialId,
                                       @Validated @RequestBody MaterialReviewDTO dto) {
        adminBusinessService.reviewMaterial(studentMaterialId, dto,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/api/admin/materials/{studentMaterialId}/restore")
    public Result<Void> restoreMaterial(HttpServletRequest request, @PathVariable Long studentMaterialId) {
        adminBusinessService.restoreMaterial(studentMaterialId,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @GetMapping("/api/admin/students/{id}/issued-items")
    public Result<List<StudentIssuedItemVO>> issuedItems(@PathVariable("id") Long id) {
        return Result.success(adminBusinessService.getStudentIssuedItems(id));
    }

    @PutMapping("/api/admin/issued-items/{issueRecordId}/issue")
    public Result<Void> issueItem(HttpServletRequest request,
                                  @PathVariable Long issueRecordId,
                                  @Validated @RequestBody ItemIssueDTO dto) {
        adminBusinessService.issueItem(issueRecordId, dto,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/api/admin/checkin/{studentId}/pay")
    public Result<Void> confirmPay(HttpServletRequest request, @PathVariable Long studentId) {
        adminBusinessService.confirmPay(studentId,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/api/admin/checkin/{studentId}/register")
    public Result<Void> confirmRegister(HttpServletRequest request, @PathVariable Long studentId) {
        adminBusinessService.confirmRegister(studentId,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @PutMapping("/api/admin/checkin/{studentId}/final")
    public Result<Void> finalCheckin(HttpServletRequest request,
                                     @PathVariable Long studentId,
                                     @Validated @RequestBody FinalCheckinDTO dto) {
        adminBusinessService.finalCheckin(studentId, dto,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request));
        return Result.success(null);
    }

    @GetMapping("/api/admin/statistics")
    public Result<AdminOverviewStatisticsVO> overviewStatistics() {
        return Result.success(statisticsService.getAdminOverviewStatistics());
    }

    @GetMapping("/api/admin/statistics/college")
    public Result<List<CollegeStatisticsVO>> collegeStatistics() {
        return Result.success(statisticsService.getCollegeStatistics());
    }

    @GetMapping("/api/admin/statistics/materials")
    public Result<List<MaterialStatisticsVO>> materialStatistics() {
        return Result.success(statisticsService.getMaterialStatistics());
    }

    @GetMapping("/api/admin/statistics/issued-items")
    public Result<List<IssuedItemStatisticsVO>> issuedItemStatistics() {
        return Result.success(statisticsService.getIssuedItemStatistics());
    }

    @GetMapping("/api/admin/statistics/abnormal")
    public Result<List<AbnormalStudentVO>> abnormalStudents() {
        return Result.success(statisticsService.getAbnormalStudents());
    }

    @GetMapping("/api/admin/export/students")
    public void exportStudents(AdminStudentQueryDTO queryDTO, HttpServletResponse response) {
        adminManagementService.exportStudents(queryDTO, response);
    }

    @GetMapping("/api/admin/export/students/template")
    public void exportStudentsTemplate(HttpServletResponse response) {
        adminManagementService.exportStudentTemplate(response);
    }

    @GetMapping("/api/admin/export/students/sample")
    public void exportStudentsSample(@RequestParam(value = "type", required = false) String type,
                                     HttpServletResponse response) {
        adminManagementService.exportStudentSample(type, response);
    }

    @GetMapping("/api/admin/export/checkin")
    public void exportCheckin(AdminStudentQueryDTO queryDTO, HttpServletResponse response) {
        adminManagementService.exportCheckin(queryDTO, response);
    }

    @GetMapping("/api/admin/export/materials")
    public void exportMaterials(AdminStudentQueryDTO queryDTO, HttpServletResponse response) {
        adminManagementService.exportMaterials(queryDTO, response);
    }

    @GetMapping("/api/admin/export/issued-items")
    public void exportIssuedItems(AdminStudentQueryDTO queryDTO, HttpServletResponse response) {
        adminManagementService.exportIssuedItems(queryDTO, response);
    }

    @GetMapping("/api/admin/export/logs")
    public void exportLogs(OperationLogQueryDTO queryDTO, HttpServletResponse response) {
        adminManagementService.exportOperationLogs(queryDTO, response);
    }

    @PostMapping("/api/admin/import/students")
    public Result<ImportBatchResultVO> importStudents(HttpServletRequest request, @RequestParam("file") MultipartFile file) {
        return Result.success(adminManagementService.importStudents(file,
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request)));
    }

    @PostMapping("/api/admin/students/rebuild-student-nos")
    public Result<Integer> rebuildStudentNos(HttpServletRequest request) {
        return Result.success(adminManagementService.rebuildStudentNos(
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request)));
    }

    @PostMapping("/api/admin/students/rebuild-identifiers")
    public Result<Integer> rebuildIdentifiers(HttpServletRequest request) {
        return Result.success(adminManagementService.rebuildIdentifiers(
                CurrentUserUtil.getCurrentUserId(request),
                CurrentUserUtil.getCurrentUsername(request),
                CurrentUserUtil.getCurrentRole(request)));
    }

    @GetMapping("/api/admin/import/batches")
    public Result<PageResult<ImportBatch>> importBatches(ImportBatchQueryDTO queryDTO) {
        return Result.success(adminManagementService.getImportBatches(queryDTO));
    }

    @GetMapping("/api/admin/import/batches/{batchId}/errors")
    public Result<List<ImportErrorDetailVO>> importErrors(@PathVariable Long batchId) {
        return Result.success(adminManagementService.getImportErrors(batchId));
    }

    @GetMapping("/api/admin/logs")
    public Result<PageResult<OperationLog>> logs(OperationLogQueryDTO queryDTO) {
        return Result.success(adminManagementService.getOperationLogs(queryDTO));
    }

    @GetMapping("/api/admin/base/options")
    public Result<AdminBaseOptionsVO> baseOptions() {
        return Result.success(adminManagementService.getBaseOptions());
    }

    @GetMapping("/api/admin/base/colleges")
    public Result<PageResult<College>> colleges(BaseDataQueryDTO queryDTO) {
        return Result.success(adminManagementService.getColleges(queryDTO));
    }

    @PostMapping("/api/admin/base/colleges")
    public Result<Long> createCollege(@Validated @RequestBody CollegeSaveDTO dto) {
        return Result.success(adminManagementService.createCollege(dto));
    }

    @PutMapping("/api/admin/base/colleges/{id}")
    public Result<Void> updateCollege(@PathVariable Long id, @Validated @RequestBody CollegeSaveDTO dto) {
        adminManagementService.updateCollege(id, dto);
        return Result.success(null);
    }

    @GetMapping("/api/admin/base/majors")
    public Result<PageResult<MajorManageVO>> majors(MajorQueryDTO queryDTO) {
        return Result.success(adminManagementService.getMajors(queryDTO));
    }

    @PostMapping("/api/admin/base/majors")
    public Result<Long> createMajor(@Validated @RequestBody MajorSaveDTO dto) {
        return Result.success(adminManagementService.createMajor(dto));
    }

    @PutMapping("/api/admin/base/majors/{id}")
    public Result<Void> updateMajor(@PathVariable Long id, @Validated @RequestBody MajorSaveDTO dto) {
        adminManagementService.updateMajor(id, dto);
        return Result.success(null);
    }

    @GetMapping("/api/admin/base/classes")
    public Result<PageResult<ClassInfoManageVO>> classes(ClassInfoQueryDTO queryDTO) {
        return Result.success(adminManagementService.getClasses(queryDTO));
    }

    @PostMapping("/api/admin/base/classes")
    public Result<Long> createClass(@Validated @RequestBody ClassInfoSaveDTO dto) {
        return Result.success(adminManagementService.createClass(dto));
    }

    @PutMapping("/api/admin/base/classes/{id}")
    public Result<Void> updateClass(@PathVariable Long id, @Validated @RequestBody ClassInfoSaveDTO dto) {
        adminManagementService.updateClass(id, dto);
        return Result.success(null);
    }

    @GetMapping("/api/admin/base/dorm-rooms")
    public Result<PageResult<DormRoomManageVO>> dormRooms(DormRoomQueryDTO queryDTO) {
        return Result.success(adminManagementService.getDormRooms(queryDTO));
    }

    @PostMapping("/api/admin/base/dorm-rooms")
    public Result<Long> createDormRoom(@Validated @RequestBody DormRoomSaveDTO dto) {
        return Result.success(adminManagementService.createDormRoom(dto));
    }

    @PutMapping("/api/admin/base/dorm-rooms/{id}")
    public Result<Void> updateDormRoom(@PathVariable Long id, @Validated @RequestBody DormRoomSaveDTO dto) {
        adminManagementService.updateDormRoom(id, dto);
        return Result.success(null);
    }

    @GetMapping("/api/admin/base/material-types")
    public Result<PageResult<MaterialType>> materialTypes(BaseDataQueryDTO queryDTO) {
        return Result.success(adminManagementService.getMaterialTypes(queryDTO));
    }

    @PostMapping("/api/admin/base/material-types")
    public Result<Long> createMaterialType(@Validated @RequestBody MaterialTypeSaveDTO dto) {
        return Result.success(adminManagementService.createMaterialType(dto));
    }

    @PutMapping("/api/admin/base/material-types/{id}")
    public Result<Void> updateMaterialType(@PathVariable Long id, @Validated @RequestBody MaterialTypeSaveDTO dto) {
        adminManagementService.updateMaterialType(id, dto);
        return Result.success(null);
    }

    @GetMapping("/api/admin/base/issued-item-types")
    public Result<PageResult<IssuedItemType>> issuedItemTypes(BaseDataQueryDTO queryDTO) {
        return Result.success(adminManagementService.getIssuedItemTypes(queryDTO));
    }

    @PostMapping("/api/admin/base/issued-item-types")
    public Result<Long> createIssuedItemType(@Validated @RequestBody IssuedItemTypeSaveDTO dto) {
        return Result.success(adminManagementService.createIssuedItemType(dto));
    }

    @PutMapping("/api/admin/base/issued-item-types/{id}")
    public Result<Void> updateIssuedItemType(@PathVariable Long id, @Validated @RequestBody IssuedItemTypeSaveDTO dto) {
        adminManagementService.updateIssuedItemType(id, dto);
        return Result.success(null);
    }

    @GetMapping("/api/admin/users")
    public Result<PageResult<UserManageVO>> users(UserQueryDTO queryDTO) {
        return Result.success(adminManagementService.getUsers(queryDTO));
    }

    @PostMapping("/api/admin/users")
    public Result<Long> createUser(@Validated @RequestBody AdminUserCreateDTO dto) {
        return Result.success(adminManagementService.createUser(dto));
    }

    @PutMapping("/api/admin/users/{id}")
    public Result<Void> updateUser(@PathVariable Long id, @Validated @RequestBody AdminUserUpdateDTO dto) {
        adminManagementService.updateUser(id, dto);
        return Result.success(null);
    }

    @PutMapping("/api/admin/users/{id}/enable")
    public Result<Void> enableUser(@PathVariable Long id) {
        adminManagementService.enableUser(id);
        return Result.success(null);
    }

    @PutMapping("/api/admin/users/{id}/disable")
    public Result<Void> disableUser(@PathVariable Long id) {
        adminManagementService.disableUser(id);
        return Result.success(null);
    }

    @PutMapping("/api/admin/users/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        adminManagementService.resetPassword(id);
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
