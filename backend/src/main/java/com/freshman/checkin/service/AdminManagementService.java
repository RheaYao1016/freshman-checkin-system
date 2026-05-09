package com.freshman.checkin.service;

import com.freshman.checkin.common.PageResult;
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
import com.freshman.checkin.dto.ImportBatchQueryDTO;
import com.freshman.checkin.dto.IssuedItemTypeSaveDTO;
import com.freshman.checkin.dto.MajorQueryDTO;
import com.freshman.checkin.dto.MajorSaveDTO;
import com.freshman.checkin.dto.MaterialTypeSaveDTO;
import com.freshman.checkin.dto.OperationLogQueryDTO;
import com.freshman.checkin.dto.UserQueryDTO;
import com.freshman.checkin.entity.ClassInfo;
import com.freshman.checkin.entity.College;
import com.freshman.checkin.entity.DormRoom;
import com.freshman.checkin.entity.ImportBatch;
import com.freshman.checkin.entity.ImportErrorRecord;
import com.freshman.checkin.entity.IssuedItemType;
import com.freshman.checkin.entity.Major;
import com.freshman.checkin.entity.MaterialType;
import com.freshman.checkin.entity.OperationLog;
import com.freshman.checkin.vo.AdminBaseOptionsVO;
import com.freshman.checkin.vo.ClassInfoManageVO;
import com.freshman.checkin.vo.DormRoomManageVO;
import com.freshman.checkin.vo.ImportBatchResultVO;
import com.freshman.checkin.vo.ImportErrorDetailVO;
import com.freshman.checkin.vo.MajorManageVO;
import com.freshman.checkin.vo.UserManageVO;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

public interface AdminManagementService {

    Long createStudent(AdminStudentCreateDTO dto, Long operatorId, String operatorName, String operatorRole);

    void updateStudent(Long studentId, AdminStudentProfileUpdateDTO dto, Long operatorId, String operatorName, String operatorRole);

    void enableStudent(Long studentId, Long operatorId, String operatorName, String operatorRole);

    void disableStudent(Long studentId, Long operatorId, String operatorName, String operatorRole);

    void exportStudents(AdminStudentQueryDTO queryDTO, HttpServletResponse response);

    void exportStudentTemplate(HttpServletResponse response);

    void exportStudentSample(String type, HttpServletResponse response);

    void exportCheckin(AdminStudentQueryDTO queryDTO, HttpServletResponse response);

    void exportMaterials(AdminStudentQueryDTO queryDTO, HttpServletResponse response);

    void exportIssuedItems(AdminStudentQueryDTO queryDTO, HttpServletResponse response);

    void exportOperationLogs(OperationLogQueryDTO queryDTO, HttpServletResponse response);

    ImportBatchResultVO importStudents(MultipartFile file, Long operatorId, String operatorName, String operatorRole);

    Integer rebuildIdentifiers(Long operatorId, String operatorName, String operatorRole);

    Integer rebuildStudentNos(Long operatorId, String operatorName, String operatorRole);

    PageResult<ImportBatch> getImportBatches(ImportBatchQueryDTO queryDTO);

    List<ImportErrorDetailVO> getImportErrors(Long batchId);

    PageResult<OperationLog> getOperationLogs(OperationLogQueryDTO queryDTO);

    AdminBaseOptionsVO getBaseOptions();

    PageResult<College> getColleges(BaseDataQueryDTO queryDTO);

    Long createCollege(CollegeSaveDTO dto);

    void updateCollege(Long id, CollegeSaveDTO dto);

    PageResult<MajorManageVO> getMajors(MajorQueryDTO queryDTO);

    Long createMajor(MajorSaveDTO dto);

    void updateMajor(Long id, MajorSaveDTO dto);

    PageResult<ClassInfoManageVO> getClasses(ClassInfoQueryDTO queryDTO);

    Long createClass(ClassInfoSaveDTO dto);

    void updateClass(Long id, ClassInfoSaveDTO dto);

    PageResult<DormRoomManageVO> getDormRooms(DormRoomQueryDTO queryDTO);

    Long createDormRoom(DormRoomSaveDTO dto);

    void updateDormRoom(Long id, DormRoomSaveDTO dto);

    PageResult<MaterialType> getMaterialTypes(BaseDataQueryDTO queryDTO);

    Long createMaterialType(MaterialTypeSaveDTO dto);

    void updateMaterialType(Long id, MaterialTypeSaveDTO dto);

    PageResult<IssuedItemType> getIssuedItemTypes(BaseDataQueryDTO queryDTO);

    Long createIssuedItemType(IssuedItemTypeSaveDTO dto);

    void updateIssuedItemType(Long id, IssuedItemTypeSaveDTO dto);

    PageResult<UserManageVO> getUsers(UserQueryDTO queryDTO);

    Long createUser(AdminUserCreateDTO dto);

    void updateUser(Long userId, AdminUserUpdateDTO dto);

    void enableUser(Long userId);

    void disableUser(Long userId);

    void resetPassword(Long userId);
}
