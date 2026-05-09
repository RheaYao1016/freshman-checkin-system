package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.ClassCounselor;
import com.freshman.checkin.entity.ClassInfo;
import com.freshman.checkin.entity.College;
import com.freshman.checkin.entity.Counselor;
import com.freshman.checkin.entity.DormBuilding;
import com.freshman.checkin.entity.DormRoom;
import com.freshman.checkin.entity.FileRecord;
import com.freshman.checkin.entity.Major;
import com.freshman.checkin.entity.MaterialReview;
import com.freshman.checkin.entity.ItemIssueRecord;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.StudentDetail;
import com.freshman.checkin.entity.SysUser;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.ClassCounselorService;
import com.freshman.checkin.service.ClassInfoService;
import com.freshman.checkin.service.CollegeService;
import com.freshman.checkin.service.CounselorService;
import com.freshman.checkin.service.DormBuildingService;
import com.freshman.checkin.service.DormRoomService;
import com.freshman.checkin.service.FileRecordService;
import com.freshman.checkin.service.MajorService;
import com.freshman.checkin.service.MaterialReviewService;
import com.freshman.checkin.service.StudentDetailService;
import com.freshman.checkin.service.StudentService;
import com.freshman.checkin.service.SysUserService;
import com.freshman.checkin.util.MaskUtil;
import com.freshman.checkin.vo.CounselorSimpleVO;
import com.freshman.checkin.vo.MaterialReviewHistoryVO;
import com.freshman.checkin.vo.StudentAssignmentVO;
import com.freshman.checkin.vo.StudentCheckinVO;
import com.freshman.checkin.vo.StudentDetailVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import com.freshman.checkin.vo.StudentMaterialVO;
import com.freshman.checkin.vo.StudentPaymentVO;
import com.freshman.checkin.vo.StudentProfileVO;
import com.freshman.checkin.mapper.ItemIssueRecordMapper;
import com.freshman.checkin.mapper.StudentMaterialMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 数据聚合器(Assembler)。
 * 负责将多个 Entity 的数据组装成前端展示用的 VO，被 AdminBusinessService、CounselorBusinessService、StudentPortalService 共享使用。
 * 不直接操作数据库，而是调用各 Service 和 Mapper 获取数据后聚合。
 */
@Component
public class StudentDataAssembler {

    private static final String LEGACY_PAYMENT_PROOF_NOTE = "历史缴费数据升级时补齐，未保留凭证附件";
    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private final StudentService studentService;
    private final SysUserService sysUserService;
    private final StudentDetailService studentDetailService;
    private final CheckinStatusService checkinStatusService;
    private final CollegeService collegeService;
    private final MajorService majorService;
    private final ClassInfoService classInfoService;
    private final DormRoomService dormRoomService;
    private final DormBuildingService dormBuildingService;
    private final ClassCounselorService classCounselorService;
    private final CounselorService counselorService;
    private final StudentMaterialMapper studentMaterialMapper;
    private final ItemIssueRecordMapper itemIssueRecordMapper;
    private final MaterialReviewService materialReviewService;
    private final MaterialProgressPolicy materialProgressPolicy;
    private final FileRecordService fileRecordService;
    private static final Pattern DIGIT_PATTERN = Pattern.compile("(\\d+)");

    public StudentDataAssembler(StudentService studentService,
                                SysUserService sysUserService,
                                StudentDetailService studentDetailService,
                                CheckinStatusService checkinStatusService,
                                CollegeService collegeService,
                                MajorService majorService,
                                ClassInfoService classInfoService,
                                DormRoomService dormRoomService,
                                DormBuildingService dormBuildingService,
                                ClassCounselorService classCounselorService,
                                CounselorService counselorService,
                                StudentMaterialMapper studentMaterialMapper,
                                ItemIssueRecordMapper itemIssueRecordMapper,
                                MaterialReviewService materialReviewService,
                                MaterialProgressPolicy materialProgressPolicy,
                                FileRecordService fileRecordService) {
        this.studentService = studentService;
        this.sysUserService = sysUserService;
        this.studentDetailService = studentDetailService;
        this.checkinStatusService = checkinStatusService;
        this.collegeService = collegeService;
        this.majorService = majorService;
        this.classInfoService = classInfoService;
        this.dormRoomService = dormRoomService;
        this.dormBuildingService = dormBuildingService;
        this.classCounselorService = classCounselorService;
        this.counselorService = counselorService;
        this.studentMaterialMapper = studentMaterialMapper;
        this.itemIssueRecordMapper = itemIssueRecordMapper;
        this.materialReviewService = materialReviewService;
        this.materialProgressPolicy = materialProgressPolicy;
        this.fileRecordService = fileRecordService;
    }

    public Student getStudentByUserId(Long userId) {
        Student student = studentService.getOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getUserId, userId)
                .last("LIMIT 1"));
        if (student == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Student record not found");
        }
        return student;
    }

    public Student getStudentById(Long studentId) {
        Student student = studentService.getById(studentId);
        if (student == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Student record not found");
        }
        return student;
    }

    public StudentDetail getStudentDetailEntity(Long studentId) {
        StudentDetail detail = studentDetailService.getOne(new LambdaQueryWrapper<StudentDetail>()
                .eq(StudentDetail::getStudentId, studentId)
                .last("LIMIT 1"));
        if (detail == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Student detail record not found");
        }
        return detail;
    }

    public CheckinStatus getCheckinStatusEntity(Long studentId) {
        CheckinStatus checkinStatus = checkinStatusService.getOne(new LambdaQueryWrapper<CheckinStatus>()
                .eq(CheckinStatus::getStudentId, studentId)
                .last("LIMIT 1"));
        if (checkinStatus == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Checkin status record not found");
        }
        return checkinStatus;
    }

    public StudentProfileVO buildProfile(Long studentId) {
        return buildProfile(studentId, true);
    }

    public StudentProfileVO buildProfile(Long studentId, boolean masked) {
        Student student = getStudentById(studentId);
        StudentDetail detail = getStudentDetailEntity(studentId);
        SysUser user = sysUserService.getById(student.getUserId());
        StudentProfileVO vo = new StudentProfileVO();
        vo.setId(student.getId());
        vo.setUsername(user == null ? null : user.getUsername());
        vo.setAdmissionNo(student.getAdmissionNo());
        vo.setStudentNo(student.getStudentNo());
        vo.setName(student.getName());
        vo.setGender(student.getGender());
        vo.setIdCard(masked ? MaskUtil.maskIdCard(student.getIdCard()) : student.getIdCard());
        vo.setBirthDate(student.getBirthDate());
        vo.setEnrollmentYear(student.getEnrollmentYear());
        vo.setAdmissionType(student.getAdmissionType());
        vo.setStudentStatus(student.getStudentStatus());
        vo.setPhone(detail.getPhone());
        vo.setEmail(detail.getEmail());
        vo.setNation(detail.getNation());
        vo.setPoliticalStatus(detail.getPoliticalStatus());
        vo.setNativePlace(detail.getNativePlace());
        vo.setHouseholdAddress(detail.getHouseholdAddress());
        vo.setCurrentAddress(detail.getCurrentAddress());
        vo.setFamilyAddress(detail.getFamilyAddress());
        vo.setEmergencyContactName(detail.getEmergencyContactName());
        vo.setEmergencyContactRelation(detail.getEmergencyContactRelation());
        vo.setEmergencyContactPhone(detail.getEmergencyContactPhone());
        vo.setArrivalTime(detail.getArrivalTime());
        vo.setArrivalStation(detail.getArrivalStation());
        vo.setTransportType(detail.getTransportType());
        vo.setNeedPickup(detail.getNeedPickup());
        vo.setHealthNote(detail.getHealthNote());
        vo.setFillStatus(detail.getFillStatus());
        vo.setSubmitTime(detail.getSubmitTime());
        vo.setRemark(detail.getRemark());
        return vo;
    }

    public StudentAssignmentVO buildAssignment(Long studentId) {
        Student student = getStudentById(studentId);
        College college = collegeService.getById(student.getCollegeId());
        Major major = majorService.getById(student.getMajorId());
        ClassInfo classInfo = classInfoService.getById(student.getClassId());
        DormRoom dormRoom = student.getDormRoomId() == null ? null : dormRoomService.getById(student.getDormRoomId());
        DormBuilding dormBuilding = dormRoom == null ? null : dormBuildingService.getById(dormRoom.getBuildingId());

        StudentAssignmentVO vo = new StudentAssignmentVO();
        if (college != null) {
            vo.setCollegeId(college.getId());
            vo.setCollegeName(college.getCollegeName());
        }
        if (major != null) {
            vo.setMajorId(major.getId());
            vo.setMajorName(major.getMajorName());
        }
        if (classInfo != null) {
            vo.setClassId(classInfo.getId());
            vo.setClassName(classInfo.getClassName());
        }
        if (dormRoom != null) {
            vo.setDormRoomId(dormRoom.getId());
            vo.setRoomNo(dormRoom.getRoomNo());
        }
        if (dormBuilding != null) {
            vo.setBuildingName(dormBuilding.getBuildingName());
            vo.setCampus(dormBuilding.getCampus());
        }

        List<ClassCounselor> relations = classCounselorService.list(new LambdaQueryWrapper<ClassCounselor>()
                .eq(ClassCounselor::getClassId, student.getClassId())
                .eq(ClassCounselor::getStatus, 1));
        List<CounselorSimpleVO> counselorList = new ArrayList<>();
        for (ClassCounselor relation : relations) {
            Counselor counselor = counselorService.getById(relation.getCounselorId());
            if (counselor == null) {
                continue;
            }
            CounselorSimpleVO item = new CounselorSimpleVO();
            item.setCounselorId(counselor.getId());
            item.setCounselorName(counselor.getName());
            item.setPhone(counselor.getPhone());
            item.setEmail(counselor.getEmail());
            item.setRelationType(relation.getRelationType());
            counselorList.add(item);
        }
        vo.setCounselorList(counselorList);
        return vo;
    }

    public StudentCheckinVO buildCheckin(Long studentId) {
        CheckinStatus checkinStatus = getCheckinStatusEntity(studentId);
        StudentCheckinVO vo = new StudentCheckinVO();
        vo.setInfoCompleted(checkinStatus.getInfoCompleted());
        vo.setInfoCompletedTime(checkinStatus.getInfoCompletedTime());
        vo.setMaterialCompleted(checkinStatus.getMaterialCompleted());
        vo.setMaterialCompletedTime(checkinStatus.getMaterialCompletedTime());
        vo.setPaymentSubmitted(checkinStatus.getPaymentSubmitted());
        vo.setPaymentSubmittedTime(checkinStatus.getPaymentSubmittedTime());
        vo.setPaymentProofFileId(checkinStatus.getPaymentProofFileId());
        vo.setPaymentProofNote(normalizePaymentProofNote(checkinStatus.getPaymentProofNote()));
        FileRecord paymentProof = getFileRecord(checkinStatus.getPaymentProofFileId());
        vo.setPaymentProofFileName(paymentProof == null ? null : paymentProof.getOriginalName());
        vo.setPaid(checkinStatus.getPaid());
        vo.setPaidTime(checkinStatus.getPaidTime());
        vo.setRegistered(checkinStatus.getRegistered());
        vo.setRegisteredTime(checkinStatus.getRegisteredTime());
        vo.setItemsIssued(checkinStatus.getItemsIssued());
        vo.setItemsIssuedTime(checkinStatus.getItemsIssuedTime());
        vo.setFinalChecked(checkinStatus.getFinalChecked());
        vo.setFinalCheckedTime(checkinStatus.getFinalCheckedTime());
        vo.setCurrentStep(checkinStatus.getCurrentStep());
        vo.setAbnormalFlag(checkinStatus.getAbnormalFlag());
        vo.setAbnormalReason(checkinStatus.getAbnormalReason());
        vo.setVersion(checkinStatus.getVersion());
        int completed = checkinStatus.getInfoCompleted() + checkinStatus.getMaterialCompleted()
                + checkinStatus.getPaid() + checkinStatus.getRegistered()
                + checkinStatus.getItemsIssued() + checkinStatus.getFinalChecked();
        vo.setProgressPercent(BigDecimal.valueOf(completed)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(6), 0, RoundingMode.HALF_UP)
                .intValue());
        return vo;
    }

    public StudentPaymentVO buildPayment(Long studentId) {
        CheckinStatus checkinStatus = getCheckinStatusEntity(studentId);
        StudentPaymentVO vo = new StudentPaymentVO();
        vo.setPaymentSubmitted(checkinStatus.getPaymentSubmitted());
        vo.setPaymentSubmittedTime(checkinStatus.getPaymentSubmittedTime());
        vo.setPaymentProofFileId(checkinStatus.getPaymentProofFileId());
        vo.setPaymentProofNote(normalizePaymentProofNote(checkinStatus.getPaymentProofNote()));
        FileRecord paymentProof = getFileRecord(checkinStatus.getPaymentProofFileId());
        vo.setPaymentProofFileName(paymentProof == null ? null : paymentProof.getOriginalName());
        vo.setPaid(checkinStatus.getPaid());
        vo.setPaidTime(checkinStatus.getPaidTime());
        return vo;
    }

    public List<StudentMaterialVO> buildMaterials(Long studentId) {
        List<StudentMaterialVO> materials = studentMaterialMapper.selectStudentMaterialsByStudentId(studentId);
        attachReviewHistory(materials);
        materialProgressPolicy.evaluate(materials);
        return materials;
    }

    public List<StudentIssuedItemVO> buildIssuedItems(Long studentId) {
        List<StudentIssuedItemVO> issuedItems = itemIssueRecordMapper.selectStudentIssuedItemsByStudentId(studentId);
        issuedItems = issuedItems.stream()
                .filter(item -> !"STUDENT_NO".equals(item.getItemCode()))
                .collect(Collectors.toList());
        attachRecommendedIdentifiers(studentId, issuedItems);
        return issuedItems;
    }

    public StudentDetailVO buildStudentDetail(Long studentId) {
        return buildStudentDetail(studentId, false);
    }

    public StudentDetailVO buildStudentDetail(Long studentId, boolean maskedProfile) {
        StudentDetailVO vo = new StudentDetailVO();
        vo.setProfile(buildProfile(studentId, maskedProfile));
        vo.setAssignment(buildAssignment(studentId));
        vo.setCheckin(buildCheckin(studentId));
        vo.setMaterials(buildMaterials(studentId));
        vo.setIssuedItems(buildIssuedItems(studentId));
        return vo;
    }

    private void attachReviewHistory(List<StudentMaterialVO> materials) {
        if (materials == null || materials.isEmpty()) {
            return;
        }
        List<Long> materialIds = materials.stream()
                .map(StudentMaterialVO::getStudentMaterialId)
                .filter(id -> id != null)
                .collect(Collectors.toList());
        if (materialIds.isEmpty()) {
            return;
        }

        List<MaterialReview> reviews = materialReviewService.list(new LambdaQueryWrapper<MaterialReview>()
                .in(MaterialReview::getStudentMaterialId, materialIds)
                .orderByDesc(MaterialReview::getReviewTime)
                .orderByDesc(MaterialReview::getId));
        Map<Long, List<MaterialReviewHistoryVO>> historyMap = new HashMap<>();
        for (MaterialReview review : reviews) {
            if (review.getStudentMaterialId() == null) {
                continue;
            }
            List<MaterialReviewHistoryVO> history = historyMap.computeIfAbsent(review.getStudentMaterialId(), key -> new ArrayList<>());
            if (history.size() >= 5) {
                continue;
            }
            MaterialReviewHistoryVO item = new MaterialReviewHistoryVO();
            item.setReviewStatus(review.getReviewStatus());
            item.setReviewComment(review.getReviewComment());
            item.setReviewTime(review.getReviewTime());
            history.add(item);
        }
        for (StudentMaterialVO material : materials) {
            material.setReviewHistory(historyMap.getOrDefault(material.getStudentMaterialId(), Collections.emptyList()));
        }
    }

    private void attachRecommendedIdentifiers(Long studentId, List<StudentIssuedItemVO> issuedItems) {
        if (issuedItems == null || issuedItems.isEmpty()) {
            return;
        }
        Student student = getStudentById(studentId);
        DormRoom dormRoom = student.getDormRoomId() == null ? null : dormRoomService.getById(student.getDormRoomId());
        DormBuilding dormBuilding = dormRoom == null ? null : dormBuildingService.getById(dormRoom.getBuildingId());
        Set<String> localReserved = new HashSet<>();
        for (StudentIssuedItemVO item : issuedItems) {
            String baseIdentifier = buildBaseIdentifier(student, dormRoom, dormBuilding, item);
            if (!StringUtils.hasText(baseIdentifier)) {
                continue;
            }
            String recommended = ensureUniqueIdentifier(item.getItemTypeId(), item.getIssueRecordId(), baseIdentifier, localReserved);
            item.setRecommendedIdentifier(recommended);
            localReserved.add(item.getItemTypeId() + "::" + recommended);
        }
    }

    private String buildBaseIdentifier(Student student, DormRoom dormRoom, DormBuilding dormBuilding, StudentIssuedItemVO item) {
        String admissionNo = StringUtils.hasText(student.getAdmissionNo()) ? student.getAdmissionNo() : String.valueOf(student.getId());
        String studentNo = StringUtils.hasText(student.getStudentNo()) ? student.getStudentNo() : extractDigits(admissionNo);
        switch (item.getItemCode()) {
            case "STUDENT_NO":
                return StringUtils.hasText(student.getStudentNo()) ? student.getStudentNo() : studentNo;
            case "CAMPUS_CARD":
                return "CARD-" + firstNonBlank(studentNo, admissionNo);
            case "DORM_KEY":
                String buildingPart = dormBuilding == null ? "DORM" : dormBuilding.getBuildingName();
                String roomPart = dormRoom == null ? "UNASSIGNED" : dormRoom.getRoomNo();
                String suffix = StringUtils.hasText(studentNo) && studentNo.length() >= 4
                        ? studentNo.substring(studentNo.length() - 4)
                        : String.valueOf(student.getId());
                return "KEY-" + buildingPart + roomPart + "-" + suffix;
            case "REGISTRATION_FORM":
                return "REG-" + admissionNo;
            case "STUDENT_HANDBOOK":
                return "HB-" + admissionNo;
            default:
                return item.getItemIdentifier();
        }
    }

    private String ensureUniqueIdentifier(Long itemTypeId, Long currentRecordId, String baseIdentifier, Set<String> localReserved) {
        String candidate = baseIdentifier;
        int suffix = 2;
        while (localReserved.contains(itemTypeId + "::" + candidate) || identifierExists(itemTypeId, currentRecordId, candidate)) {
            candidate = baseIdentifier + "-" + suffix++;
        }
        return candidate;
    }

    private boolean identifierExists(Long itemTypeId, Long currentRecordId, String identifier) {
        Long count = itemIssueRecordMapper.selectCount(new LambdaQueryWrapper<ItemIssueRecord>()
                .eq(ItemIssueRecord::getItemTypeId, itemTypeId)
                .eq(ItemIssueRecord::getItemIdentifier, identifier)
                .ne(currentRecordId != null, ItemIssueRecord::getId, currentRecordId));
        return count != null && count > 0;
    }

    private String extractDigits(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        Matcher matcher = DIGIT_PATTERN.matcher(value);
        return matcher.find() ? matcher.group(1) : value;
    }

    private String firstNonBlank(String primary, String fallback) {
        return StringUtils.hasText(primary) ? primary : fallback;
    }

    String normalizePaymentProofNote(String note) {
        if (!StringUtils.hasText(note)) {
            return note;
        }
        String trimmed = note.trim();
        if (isLegacyPaymentProofPlaceholder(trimmed)) {
            return LEGACY_PAYMENT_PROOF_NOTE;
        }
        if (!looksLikeMojibake(trimmed)) {
            return trimmed;
        }
        String repairedIso = new String(trimmed.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
        String repairedCp1252 = new String(trimmed.getBytes(WINDOWS_1252), StandardCharsets.UTF_8);
        String normalized = chooseBetterChineseText(trimmed, repairedIso, repairedCp1252);
        return isLegacyPaymentProofPlaceholder(normalized) ? LEGACY_PAYMENT_PROOF_NOTE : normalized;
    }

    private String chooseBetterChineseText(String... candidates) {
        String best = candidates[0];
        int bestScore = chineseScore(best);
        for (int i = 1; i < candidates.length; i++) {
            int score = chineseScore(candidates[i]);
            if (score > bestScore) {
                best = candidates[i];
                bestScore = score;
            }
        }
        return best;
    }

    private boolean isLegacyPaymentProofPlaceholder(String text) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        if (LEGACY_PAYMENT_PROOF_NOTE.equals(text)) {
            return true;
        }
        boolean mentionsPayment = text.contains("缴费");
        boolean mentionsHistory = text.contains("历史") || text.contains("历") || text.contains("史")
                || text.contains("åŽ†å²");
        boolean mentionsUpgrade = text.contains("升级") || text.contains("级");
        boolean mentionsBackfill = text.contains("补齐") || text.contains("补") || text.contains("齐");
        boolean mentionsProof = text.contains("凭证")
                || (text.contains("证") && text.contains("件"))
                || text.contains("附件");
        boolean mentionsRetention = text.contains("未保留")
                || (text.contains("保") && text.contains("留"))
                || text.contains("未")
                || text.contains("附");
        return mentionsPayment
                && (mentionsHistory || mentionsUpgrade || mentionsBackfill)
                && (mentionsProof || mentionsRetention);
    }

    private boolean looksLikeMojibake(String text) {
        return text.indexOf('Ã') >= 0
                || text.indexOf('Â') >= 0
                || text.indexOf('æ') >= 0
                || text.indexOf('ç') >= 0
                || text.indexOf('å') >= 0
                || text.indexOf('ä') >= 0
                || text.indexOf('ï') >= 0
                || text.indexOf('�') >= 0;
    }

    private int countChineseChars(String text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (Character.UnicodeScript.of(text.charAt(i)) == Character.UnicodeScript.HAN) {
                count++;
            }
        }
        return count;
    }

    private int chineseScore(String text) {
        return countChineseChars(text) * 10 - countReplacementChars(text);
    }

    private int countReplacementChars(String text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '�') {
                count++;
            }
        }
        return count;
    }

    private FileRecord getFileRecord(Long fileId) {
        if (fileId == null) {
            return null;
        }
        return fileRecordService.getById(fileId);
    }
}
