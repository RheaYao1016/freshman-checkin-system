package com.freshman.checkin.service.impl;

import com.freshman.checkin.entity.FileRecord;
import com.freshman.checkin.service.FileRecordService;
import com.freshman.checkin.vo.MaterialReviewHistoryVO;
import com.freshman.checkin.vo.StudentMaterialVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MaterialProgressPolicyTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldAllowApprovedOnlineMaterialWithoutFileToProgress() {
        FileRecordService fileRecordService = mock(FileRecordService.class);
        MaterialProgressPolicy policy = new MaterialProgressPolicy(fileRecordService, tempDir.toString());
        StudentMaterialVO material = buildMaterial("ONLINE", "APPROVED");
        material.setLatestFileId(1001L);
        material.setReviewTime(LocalDateTime.of(2026, 5, 1, 10, 0));

        MaterialProgressPolicy.MaterialProgressSummary summary = policy.evaluate(Collections.singletonList(material));

        assertThat(summary.isAllRequiredValid()).isTrue();
        assertThat(summary.isAbnormal()).isFalse();
        assertThat(material.getFileAvailable()).isEqualTo(0);
        assertThat(material.getProgressValid()).isEqualTo(1);
        assertThat(material.getProgressBlockReason()).isNull();
    }

    @Test
    void shouldAcceptApprovedOnlineMaterialWhenFileExists() throws Exception {
        FileRecordService fileRecordService = mock(FileRecordService.class);
        MaterialProgressPolicy policy = new MaterialProgressPolicy(fileRecordService, tempDir.toString());
        Path storedFile = Files.createDirectories(tempDir.resolve("materials")).resolve("photo.jpg");
        Files.write(storedFile, new byte[] {1, 2, 3});

        FileRecord fileRecord = new FileRecord();
        fileRecord.setId(1002L);
        fileRecord.setFilePath("materials/photo.jpg");
        when(fileRecordService.getById(1002L)).thenReturn(fileRecord);

        StudentMaterialVO material = buildMaterial("ONLINE", "APPROVED");
        material.setLatestFileId(1002L);

        MaterialProgressPolicy.MaterialProgressSummary summary = policy.evaluate(Collections.singletonList(material));

        assertThat(summary.isAllRequiredValid()).isTrue();
        assertThat(summary.isAbnormal()).isFalse();
        assertThat(material.getFileAvailable()).isEqualTo(1);
        assertThat(material.getProgressValid()).isEqualTo(1);
        assertThat(material.getProgressBlockReason()).isNull();
    }

    @Test
    void shouldKeepRejectedReasonForRequiredRejectedMaterial() {
        FileRecordService fileRecordService = mock(FileRecordService.class);
        MaterialProgressPolicy policy = new MaterialProgressPolicy(fileRecordService, tempDir.toString());
        StudentMaterialVO material = buildMaterial("ONSITE", "REJECTED");
        material.setReviewComment("照片不清晰");
        MaterialReviewHistoryVO history = new MaterialReviewHistoryVO();
        history.setReviewStatus("REJECTED");
        history.setReviewComment("照片不清晰");
        history.setReviewTime(LocalDateTime.of(2026, 5, 2, 9, 0));
        material.setReviewHistory(Collections.singletonList(history));

        MaterialProgressPolicy.MaterialProgressSummary summary = policy.evaluate(Collections.singletonList(material));

        assertThat(summary.isAllRequiredValid()).isFalse();
        assertThat(summary.isAbnormal()).isTrue();
        assertThat(summary.getAbnormalReason()).isEqualTo("近期免冠证件照： 照片不清晰");
        assertThat(material.getProgressBlockReason()).isEqualTo("近期免冠证件照： 照片不清晰");
    }

    private StudentMaterialVO buildMaterial(String submitMode, String status) {
        StudentMaterialVO material = new StudentMaterialVO();
        material.setStudentMaterialId(1L);
        material.setMaterialName("近期免冠证件照");
        material.setSubmitMode(submitMode);
        material.setMaterialStatus(status);
        material.setRequiredFlag(1);
        return material;
    }
}
