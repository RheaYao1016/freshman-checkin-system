package com.freshman.checkin.service.impl;

import com.freshman.checkin.entity.FileRecord;
import com.freshman.checkin.service.FileRecordService;
import com.freshman.checkin.vo.MaterialReviewHistoryVO;
import com.freshman.checkin.vo.StudentMaterialVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Component
public class MaterialProgressPolicy {

    private final FileRecordService fileRecordService;
    private final Path uploadRoot;

    public MaterialProgressPolicy(FileRecordService fileRecordService,
                                  @Value("${app.upload.root-path}") String uploadRootPath) {
        this.fileRecordService = fileRecordService;
        this.uploadRoot = resolveUploadRoot(uploadRootPath);
    }

    public MaterialProgressSummary evaluate(List<StudentMaterialVO> materials) {
        MaterialProgressSummary summary = new MaterialProgressSummary();
        if (materials == null || materials.isEmpty()) {
            summary.setAllRequiredValid(true);
            return summary;
        }

        StudentMaterialVO latestAbnormal = null;
        LocalDateTime latestAbnormalTime = null;
        boolean allRequiredValid = true;

        for (StudentMaterialVO material : materials) {
            MaterialEvaluation evaluation = evaluateMaterial(material);
            applyMaterialFlags(material, evaluation);

            if (isRequiredMaterial(material) && !evaluation.isValidForProgression()) {
                allRequiredValid = false;
            }
            if (evaluation.isAbnormal() || hasRejectedHistory(material)) {
                LocalDateTime abnormalTime = resolveLatestReviewTime(material);
                if (latestAbnormal == null
                        || compareAbnormal(abnormalTime, latestAbnormalTime, material, latestAbnormal) > 0) {
                    latestAbnormal = material;
                    latestAbnormalTime = abnormalTime;
                }
            }
        }

        summary.setAllRequiredValid(allRequiredValid);
        if (latestAbnormal != null) {
            summary.setAbnormal(true);
            summary.setAbnormalReason(Objects.toString(latestAbnormal.getProgressBlockReason(), null));
        }
        return summary;
    }

    public MaterialEvaluation evaluateMaterial(StudentMaterialVO material) {
        String submitMode = normalizeSubmitMode(material.getSubmitMode());
        boolean approved = "APPROVED".equals(material.getMaterialStatus());
        boolean fileAvailable = hasMaterialFile(material);

        MaterialEvaluation evaluation = new MaterialEvaluation();
        evaluation.setFileAvailable(fileAvailable);

        if ("ONLINE".equals(submitMode)) {
            if (approved) {
                evaluation.setValidForProgression(true);
                return evaluation;
            }
            return evaluation;
        }

        if ("BOTH".equals(submitMode)) {
            if (approved) {
                evaluation.setValidForProgression(true);
                return evaluation;
            }
            return evaluation;
        }

        if (approved) {
            evaluation.setValidForProgression(true);
        }
        return evaluation;
    }

    public boolean hasMaterialFile(StudentMaterialVO material) {
        if (material == null || material.getLatestFileId() == null) {
            return false;
        }
        FileRecord fileRecord = fileRecordService.getById(material.getLatestFileId());
        if (fileRecord == null || (fileRecord.getDeleted() != null && fileRecord.getDeleted() != 0)) {
            return false;
        }
        Path filePath = resolveStoredPath(fileRecord.getFilePath());
        return filePath.startsWith(uploadRoot) && Files.exists(filePath) && Files.isRegularFile(filePath);
    }

    public boolean isRequiredMaterial(StudentMaterialVO material) {
        return material != null && material.getRequiredFlag() != null && material.getRequiredFlag() == 1;
    }

    public boolean hasRejectedHistory(StudentMaterialVO material) {
        if ("REJECTED".equals(material.getMaterialStatus())) {
            return true;
        }
        MaterialReviewHistoryVO latestReview = getLatestReview(material);
        return latestReview != null && "REJECTED".equals(latestReview.getReviewStatus());
    }

    public String buildRejectedReason(StudentMaterialVO material) {
        MaterialReviewHistoryVO latestReview = getLatestReview(material);
        String reviewComment = latestReview == null ? material.getReviewComment() : latestReview.getReviewComment();
        if (StringUtils.hasText(reviewComment)) {
            return material.getMaterialName() + "： " + reviewComment.trim();
        }
        return material.getMaterialName() + "审核未通过";
    }

    private void applyMaterialFlags(StudentMaterialVO material, MaterialEvaluation evaluation) {
        material.setFileAvailable(evaluation.isFileAvailable() ? 1 : 0);
        material.setProgressValid(evaluation.isValidForProgression() ? 1 : 0);
        if (StringUtils.hasText(evaluation.getBlockReason())) {
            material.setProgressBlockReason(evaluation.getBlockReason());
        } else if (hasRejectedHistory(material)) {
            material.setProgressBlockReason(buildRejectedReason(material));
        } else {
            material.setProgressBlockReason(null);
        }
    }

    private int compareAbnormal(LocalDateTime leftTime,
                                LocalDateTime rightTime,
                                StudentMaterialVO leftMaterial,
                                StudentMaterialVO rightMaterial) {
        int timeCompare = Comparator.nullsLast(LocalDateTime::compareTo).compare(leftTime, rightTime);
        if (timeCompare != 0) {
            return timeCompare;
        }
        return Comparator.nullsLast(Long::compareTo).compare(
                leftMaterial.getStudentMaterialId(),
                rightMaterial.getStudentMaterialId()
        );
    }

    private LocalDateTime resolveLatestReviewTime(StudentMaterialVO material) {
        MaterialReviewHistoryVO latestReview = getLatestReview(material);
        if (latestReview != null && latestReview.getReviewTime() != null) {
            return latestReview.getReviewTime();
        }
        return material.getReviewTime();
    }

    private MaterialReviewHistoryVO getLatestReview(StudentMaterialVO material) {
        if (material.getReviewHistory() == null || material.getReviewHistory().isEmpty()) {
            return null;
        }
        return material.getReviewHistory().get(0);
    }

    private String normalizeSubmitMode(String submitMode) {
        return StringUtils.hasText(submitMode) ? submitMode.trim().toUpperCase(Locale.ROOT) : "";
    }

    private Path resolveStoredPath(String filePath) {
        if (!StringUtils.hasText(filePath)) {
            return uploadRoot.resolve("__missing__");
        }
        String normalizedPath = filePath.trim().replace('\\', '/');
        if (normalizedPath.startsWith("/upload/")) {
            normalizedPath = normalizedPath.substring("/upload/".length());
        } else if (normalizedPath.startsWith("upload/")) {
            normalizedPath = normalizedPath.substring("upload/".length());
        } else if (normalizedPath.startsWith("/")) {
            normalizedPath = normalizedPath.substring(1);
        }
        return uploadRoot.resolve(normalizedPath).normalize();
    }

    private Path resolveUploadRoot(String uploadRootPath) {
        Path configured = Paths.get(uploadRootPath).normalize();
        if (configured.isAbsolute()) {
            return configured;
        }
        Path currentWorkingDir = Paths.get("").toAbsolutePath().normalize();
        Path directCandidate = currentWorkingDir.resolve(configured).normalize();
        if (Files.exists(directCandidate)) {
            return directCandidate;
        }
        Path parent = currentWorkingDir.getParent();
        if (parent != null) {
            Path parentCandidate = parent.resolve(configured).normalize();
            if (Files.exists(parentCandidate)) {
                return parentCandidate;
            }
        }
        return directCandidate;
    }

    public static class MaterialProgressSummary {

        private boolean allRequiredValid;
        private boolean abnormal;
        private String abnormalReason;

        public boolean isAllRequiredValid() {
            return allRequiredValid;
        }

        public void setAllRequiredValid(boolean allRequiredValid) {
            this.allRequiredValid = allRequiredValid;
        }

        public boolean isAbnormal() {
            return abnormal;
        }

        public void setAbnormal(boolean abnormal) {
            this.abnormal = abnormal;
        }

        public String getAbnormalReason() {
            return abnormalReason;
        }

        public void setAbnormalReason(String abnormalReason) {
            this.abnormalReason = abnormalReason;
        }
    }

    public static class MaterialEvaluation {

        private boolean fileAvailable;
        private boolean validForProgression;
        private boolean abnormal;
        private String blockReason;

        public boolean isFileAvailable() {
            return fileAvailable;
        }

        public void setFileAvailable(boolean fileAvailable) {
            this.fileAvailable = fileAvailable;
        }

        public boolean isValidForProgression() {
            return validForProgression;
        }

        public void setValidForProgression(boolean validForProgression) {
            this.validForProgression = validForProgression;
        }

        public boolean isAbnormal() {
            return abnormal;
        }

        public void setAbnormal(boolean abnormal) {
            this.abnormal = abnormal;
        }

        public String getBlockReason() {
            return blockReason;
        }

        public void setBlockReason(String blockReason) {
            this.blockReason = blockReason;
        }
    }
}
