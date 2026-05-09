package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.freshman.checkin.common.PageResult;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.constant.CheckinStepConstants;
import com.freshman.checkin.constant.IssueStatusConstants;
import com.freshman.checkin.constant.MaterialStatusConstants;
import com.freshman.checkin.dto.AdminStudentQueryDTO;
import com.freshman.checkin.dto.FinalCheckinDTO;
import com.freshman.checkin.dto.ItemIssueDTO;
import com.freshman.checkin.dto.MaterialReviewDTO;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.IssuedItemType;
import com.freshman.checkin.entity.ItemIssueRecord;
import com.freshman.checkin.entity.MaterialReview;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.StudentMaterial;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.mapper.CheckinStatusMapper;
import com.freshman.checkin.mapper.ItemIssueRecordMapper;
import com.freshman.checkin.mapper.StudentMapper;
import com.freshman.checkin.mapper.StudentMaterialMapper;
import com.freshman.checkin.service.AdminBusinessService;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.IssuedItemTypeService;
import com.freshman.checkin.service.ItemIssueRecordService;
import com.freshman.checkin.service.MaterialStatusFlowService;
import com.freshman.checkin.service.MaterialReviewService;
import com.freshman.checkin.service.OperationLogHelper;
import com.freshman.checkin.service.StudentMaterialService;
import com.freshman.checkin.service.StudentService;
import com.freshman.checkin.vo.AdminStudentListVO;
import com.freshman.checkin.vo.StudentDetailVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import com.freshman.checkin.vo.StudentMaterialVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 管理员端核心业务服务。
 * 负责学生查询、详情聚合、材料核验、发放事项、缴费/注册确认、最终报到等操作。
 * 涉及 checkin_status、student_material、item_issue_record 等核心表的写操作，
 * 使用 @Transactional 保证多表更新的一致性。
 */
@Service
public class AdminBusinessServiceImpl implements AdminBusinessService {

    private final StudentMapper studentMapper;
    private final StudentDataAssembler studentDataAssembler;
    private final StudentMaterialService studentMaterialService;
    private final StudentMaterialMapper studentMaterialMapper;
    private final MaterialReviewService materialReviewService;
    private final CheckinStatusService checkinStatusService;
    private final CheckinStatusMapper checkinStatusMapper;
    private final ItemIssueRecordService itemIssueRecordService;
    private final ItemIssueRecordMapper itemIssueRecordMapper;
    private final IssuedItemTypeService issuedItemTypeService;
    private final StudentService studentService;
    private final MaterialStatusFlowService materialStatusFlowService;
    private final MaterialProgressPolicy materialProgressPolicy;
    private final OperationLogHelper operationLogHelper;

    public AdminBusinessServiceImpl(StudentMapper studentMapper,
                                    StudentDataAssembler studentDataAssembler,
                                    StudentMaterialService studentMaterialService,
                                    StudentMaterialMapper studentMaterialMapper,
                                    MaterialReviewService materialReviewService,
                                    CheckinStatusService checkinStatusService,
                                    CheckinStatusMapper checkinStatusMapper,
                                    ItemIssueRecordService itemIssueRecordService,
                                    ItemIssueRecordMapper itemIssueRecordMapper,
                                    IssuedItemTypeService issuedItemTypeService,
                                    StudentService studentService,
                                    MaterialStatusFlowService materialStatusFlowService,
                                    MaterialProgressPolicy materialProgressPolicy,
                                    OperationLogHelper operationLogHelper) {
        this.studentMapper = studentMapper;
        this.studentDataAssembler = studentDataAssembler;
        this.studentMaterialService = studentMaterialService;
        this.studentMaterialMapper = studentMaterialMapper;
        this.materialReviewService = materialReviewService;
        this.checkinStatusService = checkinStatusService;
        this.checkinStatusMapper = checkinStatusMapper;
        this.itemIssueRecordService = itemIssueRecordService;
        this.itemIssueRecordMapper = itemIssueRecordMapper;
        this.issuedItemTypeService = issuedItemTypeService;
        this.studentService = studentService;
        this.materialStatusFlowService = materialStatusFlowService;
        this.materialProgressPolicy = materialProgressPolicy;
        this.operationLogHelper = operationLogHelper;
    }

    /**
     * 分页查询学生列表（管理员端）。
     * 执行多表联查（student + college + major + class_info + dorm + student_detail + checkin_status），
     * 支持按关键字、学院、专业、班级、报到步骤状态等条件筛选，以及按多个字段排序。
     * 纯读操作，无需事务。
     */
    @Override
    public PageResult<AdminStudentListVO> getStudents(AdminStudentQueryDTO queryDTO) {
        sanitizeStudentQuery(queryDTO);
        Page<AdminStudentListVO> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        List<AdminStudentListVO> records = studentMapper.selectAdminStudentPage(page, queryDTO);
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    /**
     * 获取学生完整详情。
     * 聚合个人资料、分班信息、报到进度、材料列表、发放事项五部分数据。
     */
    @Override
    public StudentDetailVO getStudentDetail(Long studentId) {
        return studentDataAssembler.buildStudentDetail(studentId);
    }

    /**
     * 获取某学生的材料列表。
     * 返回该学生所有需提交的材料及其状态、审核历史。
     */
    @Override
    public List<StudentMaterialVO> getStudentMaterials(Long studentId) {
        studentDataAssembler.getStudentById(studentId);
        return studentDataAssembler.buildMaterials(studentId);
    }

    /**
     * 核验学生材料。
     * 涉及事务（@Transactional）：需要保证 student_material 状态更新、material_review 插入、
     * checkin_status 材料完成标记三者一致。
     *
     * 乐观锁：通过 studentMaterialMapper.conditionalReview 的 WHERE version=#{version} 条件实现，
     * 当 version 不匹配或状态不是待审核时会返回更新行数为 0。
     * 流程控制：如果审核通过且所有必需材料已通过 -> 推进 checkin_status 到 MATERIAL_COMPLETED；
     * 如果驳回 -> 将 checkin_status.material_completed 重新设为 0，流程回退到上一步。
     *
     * @param studentMaterialId 学生材料记录ID
     * @param dto 审核参数（reviewStatus: APPROVED/REJECTED, reviewComment: 审核意见）
     * @param operatorId 操作人ID
     * @param operatorName 操作人姓名
     * @param operatorRole 操作人角色
     */
    // KEYWORD: reviewMaterial 材料核验 @Transactional 事务 乐观锁 conditionReview version检查
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewMaterial(Long studentMaterialId, MaterialReviewDTO dto, Long operatorId, String operatorName, String operatorRole) {
        if (!MaterialStatusConstants.APPROVED.equals(dto.getReviewStatus())
                && !MaterialStatusConstants.REJECTED.equals(dto.getReviewStatus())) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "reviewStatus must be APPROVED or REJECTED");
        }

        StudentMaterial studentMaterial = studentMaterialService.getById(studentMaterialId);
        if (studentMaterial == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Student material record not found");
        }

        // 条件更新：仅当 version 匹配且材料处于待审核状态时才更新成功
        int updated = studentMaterialMapper.conditionalReview(studentMaterial.getId(),
                dto.getReviewStatus(), operatorId, dto.getReviewComment(), studentMaterial.getVersion());
        // 条件更新影响行数为 0，说明已被其他管理员审核或乐观锁 version 已变更
        if (updated == 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "Material already reviewed or version conflict");
        }

        // 保存审核记录到 material_review 表
        MaterialReview review = new MaterialReview();
        review.setStudentMaterialId(studentMaterial.getId());
        review.setFileId(studentMaterial.getLatestFileId());
        review.setStudentId(studentMaterial.getStudentId());
        review.setReviewerId(operatorId);
        review.setReviewStatus(dto.getReviewStatus());
        review.setReviewComment(dto.getReviewComment());
        review.setReviewTime(LocalDateTime.now());
        materialReviewService.save(review);

        materialStatusFlowService.refreshCheckinStatusForMaterials(studentMaterial.getStudentId(), operatorId);

        operationLogHelper.log("MATERIAL_REVIEW", "REVIEW_" + dto.getReviewStatus(),
                "核验学生材料", studentMaterial.getId(), "student_material",
                operatorId, operatorName, operatorRole);
    }

    /**
     * 撤回已审核材料，回到待核验状态。
     * 允许从 APPROVED / REJECTED 回退；如果存在当前附件则回退到 SUBMITTED，否则回退到 PENDING。
     * 已进入缴费及之后步骤的学生不允许撤回已通过审核，避免产生跨流程不一致状态。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restoreMaterial(Long studentMaterialId, Long operatorId, String operatorName, String operatorRole) {
        StudentMaterial studentMaterial = studentMaterialService.getById(studentMaterialId);
        if (studentMaterial == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Student material record not found");
        }
        if (!MaterialStatusConstants.APPROVED.equals(studentMaterial.getMaterialStatus())
                && !MaterialStatusConstants.REJECTED.equals(studentMaterial.getMaterialStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "Only approved or rejected materials can be restored");
        }

        CheckinStatus checkinStatus = studentDataAssembler.getCheckinStatusEntity(studentMaterial.getStudentId());
        if (MaterialStatusConstants.APPROVED.equals(studentMaterial.getMaterialStatus()) && hasReachedPaidOrLater(checkinStatus)) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前学生已进入缴费及后续流程，请先处理后续业务后再撤回已通过审核的材料");
        }

        studentMaterial.setMaterialStatus(studentMaterial.getLatestFileId() != null
                ? MaterialStatusConstants.SUBMITTED
                : MaterialStatusConstants.PENDING);
        if (studentMaterial.getLatestFileId() == null) {
            studentMaterial.setSubmitTime(null);
        }
        studentMaterial.setReviewerId(null);
        studentMaterial.setReviewTime(null);
        studentMaterial.setReviewComment(null);
        studentMaterialService.updateById(studentMaterial);
        materialStatusFlowService.refreshCheckinStatusForMaterials(studentMaterial.getStudentId(), null);

        operationLogHelper.log("MATERIAL_REVIEW", "RESTORE_MATERIAL", "撤回材料审核",
                studentMaterialId, "student_material", operatorId, operatorName, operatorRole);
    }

    /**
     * 获取某学生的发放事项列表。
     */
    @Override
    public List<StudentIssuedItemVO> getStudentIssuedItems(Long studentId) {
        studentDataAssembler.getStudentById(studentId);
        return studentDataAssembler.buildIssuedItems(studentId);
    }

    /**
     * 发放报到事项（如校园卡、宿舍钥匙等）。
     * 涉及事务：需要保证 item_issue_record 更新 + checkin_status 步骤推进一致。
     *
     * 乐观锁：通过 itemIssueRecordMapper.conditionalIssue 的 WHERE version 实现，
     * 如果已发放或 version 不匹配则更新行数为 0。
     * 流程控制：发放后检查该学生所有必需事项是否均已发放，
     * 如果是则自动推进 checkin_status.currentStep 到 ITEMS_ISSUED。
     * 编号唯一性：如果该事项需要编号(needIdentifier=1)，调用 resolveUniqueIdentifier 保证编号不重复。
     *
     * @param issueRecordId 发放记录ID
     * @param dto 发放参数（itemIdentifier: 编号, remark: 备注）
     */
    // KEYWORD: issueItem 发放事项 @Transactional 事务 乐观锁 conditionalIssue 编号唯一性
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void issueItem(Long issueRecordId, ItemIssueDTO dto, Long operatorId, String operatorName, String operatorRole) {
        ItemIssueRecord issueRecord = itemIssueRecordService.getById(issueRecordId);
        if (issueRecord == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "发放记录不存在");
        }
        assertCanIssueItem(issueRecord.getStudentId());
        IssuedItemType itemType = issuedItemTypeService.getById(issueRecord.getItemTypeId());
        if (itemType == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "发放事项类型不存在");
        }
        // 如果需要编号但请求中未提供，校验不通过
        if (itemType.getNeedIdentifier() != null && itemType.getNeedIdentifier() == 1
                && !StringUtils.hasText(dto.getItemIdentifier())) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "itemIdentifier is required for this item");
        }

        // 确保编号唯一（如多张校园卡编号不能重复）
        String finalIdentifier = resolveUniqueIdentifier(issueRecord, itemType, dto.getItemIdentifier());
        int updated = itemIssueRecordMapper.conditionalIssue(issueRecordId, finalIdentifier,
                operatorId, dto.getRemark(), issueRecord.getVersion());
        // 条件更新影响行数为 0，说明事项已被发放或乐观锁 version 已变更
        if (updated == 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该事项已发放或状态已变化，请刷新后重试");
        }

        List<StudentIssuedItemVO> records = studentDataAssembler.buildIssuedItems(issueRecord.getStudentId());
        // 检查所有"必需"事项是否已全部发放
        boolean allIssued = records.stream()
                .filter(item -> item.getDefaultRequired() != null && item.getDefaultRequired() == 1)
                .allMatch(item -> IssueStatusConstants.ISSUED.equals(item.getIssueStatus()));
        // 全部必需事项已发放，推进流程步骤
        if (allIssued) {
            CheckinStatus checkinStatus = studentDataAssembler.getCheckinStatusEntity(issueRecord.getStudentId());
            CheckinStatus originalStatus = CheckinStatusProgressSupport.copyOf(checkinStatus);
            checkinStatus.setItemsIssued(1);
            if (checkinStatus.getItemsIssuedTime() == null) {
                checkinStatus.setItemsIssuedTime(LocalDateTime.now());
            }
            if (checkinStatus.getItemsOperatorId() == null) {
                checkinStatus.setItemsOperatorId(operatorId);
            }
            checkinStatus.setCurrentStep(CheckinStatusProgressSupport.resolveCurrentStep(checkinStatus));
            if (CheckinStatusProgressSupport.hasItemsIssuedChange(originalStatus, checkinStatus)) {
                checkinStatusService.updateById(checkinStatus);
            }
        }

        operationLogHelper.log("ITEM_ISSUE", "ISSUE_ITEM", "发放报到事项",
                issueRecordId, "item_issue_record", operatorId, operatorName, operatorRole);
    }

    private String resolveUniqueIdentifier(ItemIssueRecord issueRecord, IssuedItemType itemType, String requestedIdentifier) {
        if (!StringUtils.hasText(requestedIdentifier)) {
            return requestedIdentifier;
        }
        String baseIdentifier = requestedIdentifier.trim();
        String candidate = baseIdentifier;
        int suffix = 2;
        while (itemIssueRecordMapper.selectCount(new LambdaQueryWrapper<ItemIssueRecord>()
                .eq(ItemIssueRecord::getItemTypeId, itemType.getId())
                .eq(ItemIssueRecord::getItemIdentifier, candidate)
                .ne(ItemIssueRecord::getId, issueRecord.getId())) > 0) {
            candidate = baseIdentifier + "-" + suffix++;
        }
        return candidate;
    }

    /**
     * 确认学生缴费完成。
     * 涉及表：checkin_status（通过条件更新设置 paid = 1，需满足前置条件）。
     * 事务原因：缴费确认状态变更需与后续操作保持原子性。
     *
     * @param studentId 学生ID
     * @param operatorId 操作人ID
     * @param operatorName 操作人姓名
     * @param operatorRole 操作人角色
     */
    // KEYWORD: confirmPay 确认缴费 @Transactional 条件更新 WHERE前置检查 assertCanConfirmPay
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmPay(Long studentId, Long operatorId, String operatorName, String operatorRole) {
        assertCanConfirmPay(studentId);
        int updated = checkinStatusMapper.confirmPay(studentId, operatorId);
        // 条件更新未命中，可能是已确认缴费或前置条件不满足
        if (updated == 0) {
            CheckinStatus status = studentDataAssembler.getCheckinStatusEntity(studentId);
            if (status.getPaid() != null && status.getPaid() == 1) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "该学生已确认缴费");
            }
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能确认缴费，请先完成信息填报和材料核验");
        }
        operationLogHelper.log("CHECKIN", "CONFIRM_PAY", "确认学生缴费",
                studentId, "student", operatorId, operatorName, operatorRole);
    }

    /**
     * 确认学生完成学籍注册。
     * 涉及表：checkin_status（通过条件更新设置 registered = 1，需满足前置条件）。
     * 事务原因：注册确认状态变更需与后续操作保持原子性。
     *
     * @param studentId 学生ID
     * @param operatorId 操作人ID
     * @param operatorName 操作人姓名
     * @param operatorRole 操作人角色
     */
    // KEYWORD: confirmRegister 确认注册 @Transactional 条件更新 WHERE前置检查 assertCanConfirmRegister
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmRegister(Long studentId, Long operatorId, String operatorName, String operatorRole) {
        assertCanConfirmRegister(studentId);
        int updated = checkinStatusMapper.confirmRegister(studentId, operatorId);
        // 条件更新未命中，可能是已注册或前置条件不满足
        if (updated == 0) {
            CheckinStatus status = studentDataAssembler.getCheckinStatusEntity(studentId);
            if (status.getRegistered() != null && status.getRegistered() == 1) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "该学生已确认注册");
            }
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能确认注册，请先完成缴费并确认材料状态正常");
        }
        operationLogHelper.log("CHECKIN", "CONFIRM_REGISTER", "确认学生注册",
                studentId, "student", operatorId, operatorName, operatorRole);
    }

    /**
     * 最终报到确认，是报到流程的最后一步。
     * 涉及表：checkin_status（条件更新 + 推进流程 + 乐观锁version）。
     * 前置检查：通过 validateFinalCheckinMaterials 检查所有必需材料均已审核通过且文件可访问。
     * 乐观锁：通过 finalCheckin 的 WHERE 条件 + dto.getVersion() 实现。
     * 事务原因：前置检查与状态更新需保持原子性。
     *
     * @param studentId 学生ID
     * @param dto 最终报到数据（乐观锁 version、备注）
     * @param operatorId 操作人ID
     * @param operatorName 操作人姓名
     * @param operatorRole 操作人角色
     */
    // KEYWORD: finalCheckin 最终报到 @Transactional 条件更新 乐观锁version 6步前置检查
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finalCheckin(Long studentId, FinalCheckinDTO dto, Long operatorId, String operatorName, String operatorRole) {
        assertCanFinalCheckin(studentId);
        int updated = checkinStatusMapper.finalCheckin(studentId, operatorId, dto.getVersion(), dto.getRemark());
        // 条件更新未命中，可能已最终报到、version 冲突或前置条件不满足
        if (updated == 0) {
            CheckinStatus status = studentDataAssembler.getCheckinStatusEntity(studentId);
            if (status.getFinalChecked() != null && status.getFinalChecked() == 1) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "该学生已完成最终报到");
            }
            if (!dto.getVersion().equals(status.getVersion())) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "数据版本已变化，请刷新页面后重试");
            }
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能完成最终报到，请先完成前置流程");
        }
        operationLogHelper.log("CHECKIN", "FINAL_CHECKIN", "确认学生最终报到",
                studentId, "student", operatorId, operatorName, operatorRole);
    }

    private boolean hasReachedPaidOrLater(CheckinStatus checkinStatus) {
        return Objects.equals(checkinStatus.getPaid(), 1)
                || Objects.equals(checkinStatus.getRegistered(), 1)
                || Objects.equals(checkinStatus.getItemsIssued(), 1)
                || Objects.equals(checkinStatus.getFinalChecked(), 1)
                || CheckinStepConstants.PAID.equals(checkinStatus.getCurrentStep())
                || CheckinStepConstants.REGISTERED.equals(checkinStatus.getCurrentStep())
                || CheckinStepConstants.ITEMS_ISSUED.equals(checkinStatus.getCurrentStep())
                || CheckinStepConstants.FINISHED.equals(checkinStatus.getCurrentStep());
    }

    private void assertCanConfirmPay(Long studentId) {
        MaterialGateContext context = buildMaterialGateContext(studentId);
        CheckinStatus status = context.getStatus();
        if (status.getPaid() != null && status.getPaid() == 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该学生已确认缴费");
        }
        if (status.getPaymentSubmitted() == null || status.getPaymentSubmitted() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能确认缴费，学生尚未提交缴费凭证");
        }
        if (status.getPaymentProofFileId() == null) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能确认缴费，学生尚未上传缴费凭证");
        }
        if (context.getMaterialSummary().isAbnormal()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, resolveMaterialAbnormalMessage(context, status));
        }
        if (status.getInfoCompleted() == null || status.getInfoCompleted() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能确认缴费，请先完成信息填报");
        }
        if (!context.getMaterialSummary().isAllRequiredValid()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, resolveMaterialIncompleteMessage(context.getMaterials()));
        }
    }

    private void sanitizeStudentQuery(AdminStudentQueryDTO queryDTO) {
        if (queryDTO == null) {
            return;
        }
        queryDTO.setKeyword(normalizeFuzzyKeyword(queryDTO.getKeyword()));
    }

    private String normalizeKeyword(String keyword) {
        return StringUtils.hasText(keyword) ? keyword.trim() : null;
    }

    private String normalizeFuzzyKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return null;
        }
        String compact = keyword.replaceAll("\\s+", "");
        return StringUtils.hasText(compact) ? compact : null;
    }

    private void assertCanConfirmRegister(Long studentId) {
        MaterialGateContext context = buildMaterialGateContext(studentId);
        CheckinStatus status = context.getStatus();
        if (status.getRegistered() != null && status.getRegistered() == 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该学生已确认注册");
        }
        if (context.getMaterialSummary().isAbnormal()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, resolveMaterialAbnormalMessage(context, status));
        }
        if (status.getPaid() == null || status.getPaid() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能确认注册，请先完成缴费");
        }
        if (!context.getMaterialSummary().isAllRequiredValid()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, resolveMaterialIncompleteMessage(context.getMaterials()));
        }
    }

    private void assertCanIssueItem(Long studentId) {
        MaterialGateContext context = buildMaterialGateContext(studentId);
        CheckinStatus status = context.getStatus();
        if (context.getMaterialSummary().isAbnormal()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, resolveMaterialAbnormalMessage(context, status));
        }
        if (status.getRegistered() == null || status.getRegistered() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能发放事项，请先完成注册");
        }
        if (!context.getMaterialSummary().isAllRequiredValid()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, resolveMaterialIncompleteMessage(context.getMaterials()));
        }
    }

    private void assertCanFinalCheckin(Long studentId) {
        MaterialGateContext context = buildMaterialGateContext(studentId);
        CheckinStatus status = context.getStatus();
        if (context.getMaterialSummary().isAbnormal()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, resolveMaterialAbnormalMessage(context, status));
        }
        if (status.getInfoCompleted() == null || status.getInfoCompleted() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能最终报到，请先完成信息填报");
        }
        if (!context.getMaterialSummary().isAllRequiredValid()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, resolveMaterialIncompleteMessage(context.getMaterials()));
        }
        if (status.getPaid() == null || status.getPaid() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能最终报到，请先完成缴费");
        }
        if (status.getRegistered() == null || status.getRegistered() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能最终报到，请先完成注册");
        }
        if (status.getItemsIssued() == null || status.getItemsIssued() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前不能最终报到，请先完成事项发放");
        }
    }

    private MaterialGateContext buildMaterialGateContext(Long studentId) {
        materialStatusFlowService.refreshCheckinStatusForMaterials(studentId, null);
        CheckinStatus status = studentDataAssembler.getCheckinStatusEntity(studentId);
        List<StudentMaterialVO> materials = studentDataAssembler.buildMaterials(studentId);
        MaterialProgressPolicy.MaterialProgressSummary materialSummary = materialProgressPolicy.evaluate(materials);
        return new MaterialGateContext(status, materials, materialSummary);
    }

    private String resolveAbnormalMessage(CheckinStatus status) {
        if (StringUtils.hasText(status.getAbnormalReason())) {
            return "当前学生仍处于异常状态，请先处理：" + status.getAbnormalReason();
        }
        return "当前学生仍处于异常状态，请先修复材料问题";
    }

    private String resolveMaterialAbnormalMessage(MaterialGateContext context, CheckinStatus status) {
        if (StringUtils.hasText(context.getMaterialSummary().getAbnormalReason())) {
            return "当前学生仍处于异常状态，请先处理：" + context.getMaterialSummary().getAbnormalReason();
        }
        return resolveAbnormalMessage(status);
    }

    private String resolveMaterialIncompleteMessage(List<StudentMaterialVO> materials) {
        StudentMaterialVO blockingMaterial = materials.stream()
                .filter(materialProgressPolicy::isRequiredMaterial)
                .filter(material -> material.getProgressValid() == null || material.getProgressValid() != 1)
                .findFirst()
                .orElse(null);
        if (blockingMaterial != null && StringUtils.hasText(blockingMaterial.getProgressBlockReason())) {
            return blockingMaterial.getProgressBlockReason();
        }
        return "必交材料尚未真实完成，暂不能继续后续流程";
    }

    private static class MaterialGateContext {

        private final CheckinStatus status;
        private final List<StudentMaterialVO> materials;
        private final MaterialProgressPolicy.MaterialProgressSummary materialSummary;

        private MaterialGateContext(CheckinStatus status,
                                    List<StudentMaterialVO> materials,
                                    MaterialProgressPolicy.MaterialProgressSummary materialSummary) {
            this.status = status;
            this.materials = materials;
            this.materialSummary = materialSummary;
        }

        public CheckinStatus getStatus() {
            return status;
        }

        public List<StudentMaterialVO> getMaterials() {
            return materials;
        }

        public MaterialProgressPolicy.MaterialProgressSummary getMaterialSummary() {
            return materialSummary;
        }
    }
}
