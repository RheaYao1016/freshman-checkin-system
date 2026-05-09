package com.freshman.checkin.service.impl;

import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.Student;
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
import com.freshman.checkin.vo.StudentPaymentVO;
import com.freshman.checkin.mapper.ItemIssueRecordMapper;
import com.freshman.checkin.mapper.StudentMaterialMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudentDataAssemblerTest {

    private final StudentService studentService = mock(StudentService.class);
    private final SysUserService sysUserService = mock(SysUserService.class);
    private final StudentDetailService studentDetailService = mock(StudentDetailService.class);
    private final CheckinStatusService checkinStatusService = mock(CheckinStatusService.class);
    private final CollegeService collegeService = mock(CollegeService.class);
    private final MajorService majorService = mock(MajorService.class);
    private final ClassInfoService classInfoService = mock(ClassInfoService.class);
    private final DormRoomService dormRoomService = mock(DormRoomService.class);
    private final DormBuildingService dormBuildingService = mock(DormBuildingService.class);
    private final ClassCounselorService classCounselorService = mock(ClassCounselorService.class);
    private final CounselorService counselorService = mock(CounselorService.class);
    private final StudentMaterialMapper studentMaterialMapper = mock(StudentMaterialMapper.class);
    private final ItemIssueRecordMapper itemIssueRecordMapper = mock(ItemIssueRecordMapper.class);
    private final MaterialReviewService materialReviewService = mock(MaterialReviewService.class);
    private final MaterialProgressPolicy materialProgressPolicy = mock(MaterialProgressPolicy.class);
    private final FileRecordService fileRecordService = mock(FileRecordService.class);

    private StudentDataAssembler assembler;

    @BeforeEach
    void setUp() {
        assembler = new StudentDataAssembler(
                studentService,
                sysUserService,
                studentDetailService,
                checkinStatusService,
                collegeService,
                majorService,
                classInfoService,
                dormRoomService,
                dormBuildingService,
                classCounselorService,
                counselorService,
                studentMaterialMapper,
                itemIssueRecordMapper,
                materialReviewService,
                materialProgressPolicy,
                fileRecordService
        );
    }

    @Test
    void shouldRepairMojibakePaymentProofNote() {
        Student student = new Student();
        student.setId(10L);
        CheckinStatus status = new CheckinStatus();
        status.setPaymentProofNote("ç°åºç¼´è´¹ï¼å¾®ä¿¡æ¯ä»");

        when(studentService.getById(10L)).thenReturn(student);
        when(checkinStatusService.getOne(any())).thenReturn(status);

        StudentPaymentVO payment = assembler.buildPayment(10L);

        assertThat(payment.getPaymentProofNote()).isEqualTo("现场缴费，微信支付");
    }

    @Test
    void shouldNormalizeLegacyPaymentProofPlaceholder() {
        assertThat(assembler.normalizePaymentProofNote("历史缴费数据未保留缴费凭证附件"))
                .isEqualTo("历史缴费数据升级时补齐，未保留凭证附件");
    }

    @Test
    void shouldNormalizeLegacyPaymentProofPlaceholderWithBrokenCharacters() {
        assertThat(assembler.normalizePaymentProofNote("�??史缴费�?�据�?级�?�补齐�?�?�保�??�?�证�??件"))
                .isEqualTo("历史缴费数据升级时补齐，未保留凭证附件");
    }

    @Test
    void shouldNormalizeLegacyPaymentProofPlaceholderFromCp1252Mojibake() {
        assertThat(assembler.normalizePaymentProofNote("åŽ†å²ç¼´è´¹æ•°æ®å‡çº§æ—¶è¡¥é½ï¼Œæœªä¿ç•™å‡­è¯é™„ä»¶"))
                .isEqualTo("历史缴费数据升级时补齐，未保留凭证附件");
    }
}
