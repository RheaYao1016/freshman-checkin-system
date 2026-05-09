-- =========================================================================
-- 演示期 checkin_status 版本冲突收敛脚本
-- 说明：
--   1. 只修复当前运行库中的状态一致性问题，不改表结构。
--   2. 可重复执行；用于演示前统一收敛 checkin_status / student_material / item_issue_record
--      的派生状态，减少误报型 version 冲突。
--   3. 核心目标：
--      - abnormal_reason 中的 NULL / '' / 纯空白统一为 NULL
--      - material_completed 按“必交材料是否全部 APPROVED”重算
--      - items_issued 按“必需事项是否全部 ISSUED”重算
--      - final_checked 仅在前置状态仍成立时保留，否则回退为 0
--      - current_step 按当前业务规则重新派生
-- =========================================================================

SET NAMES utf8mb4;
USE freshman_checkin;

START TRANSACTION;

UPDATE checkin_status
SET abnormal_reason = NULL
WHERE abnormal_reason IS NOT NULL
  AND TRIM(abnormal_reason) = '';

DROP TEMPORARY TABLE IF EXISTS tmp_latest_material_review;
CREATE TEMPORARY TABLE tmp_latest_material_review (
    student_material_id BIGINT NOT NULL PRIMARY KEY,
    review_status VARCHAR(20) NULL,
    review_comment VARCHAR(255) NULL,
    review_time DATETIME NULL
);

INSERT INTO tmp_latest_material_review (student_material_id, review_status, review_comment, review_time)
SELECT student_material_id,
       review_status,
       review_comment,
       review_time
FROM (
    SELECT mr.student_material_id,
           mr.review_status,
           mr.review_comment,
           mr.review_time,
           mr.id,
           ROW_NUMBER() OVER (
               PARTITION BY mr.student_material_id
               ORDER BY mr.review_time DESC, mr.id DESC
           ) AS rn
    FROM material_review mr
) ranked
WHERE ranked.rn = 1;

DROP TEMPORARY TABLE IF EXISTS tmp_material_rollup;
CREATE TEMPORARY TABLE tmp_material_rollup (
    student_id BIGINT NOT NULL PRIMARY KEY,
    required_total INT NOT NULL,
    required_approved_total INT NOT NULL,
    abnormal_total INT NOT NULL
);

INSERT INTO tmp_material_rollup (student_id, required_total, required_approved_total, abnormal_total)
SELECT sm.student_id,
       SUM(CASE WHEN sm.required_flag = 1 THEN 1 ELSE 0 END) AS required_total,
       SUM(CASE WHEN sm.required_flag = 1 AND sm.material_status = 'APPROVED' THEN 1 ELSE 0 END) AS required_approved_total,
       SUM(CASE
               WHEN sm.required_flag = 1
                    AND (sm.material_status = 'REJECTED' OR lmr.review_status = 'REJECTED')
               THEN 1 ELSE 0
           END) AS abnormal_total
FROM student_material sm
LEFT JOIN tmp_latest_material_review lmr
       ON lmr.student_material_id = sm.id
GROUP BY sm.student_id;

DROP TEMPORARY TABLE IF EXISTS tmp_latest_abnormal_reason;
CREATE TEMPORARY TABLE tmp_latest_abnormal_reason (
    student_id BIGINT NOT NULL PRIMARY KEY,
    abnormal_reason VARCHAR(255) NULL
);

INSERT INTO tmp_latest_abnormal_reason (student_id, abnormal_reason)
SELECT student_id,
       abnormal_reason
FROM (
    SELECT sm.student_id,
           CASE
               WHEN TRIM(COALESCE(lmr.review_comment, '')) <> '' THEN CONCAT(mt.material_name, '： ', TRIM(lmr.review_comment))
               WHEN TRIM(COALESCE(sm.review_comment, '')) <> '' THEN CONCAT(mt.material_name, '： ', TRIM(sm.review_comment))
               ELSE CONCAT(mt.material_name, '审核未通过')
           END AS abnormal_reason,
           COALESCE(lmr.review_time, sm.review_time, sm.update_time, sm.create_time) AS abnormal_time,
           sm.id AS student_material_id,
           ROW_NUMBER() OVER (
               PARTITION BY sm.student_id
               ORDER BY COALESCE(lmr.review_time, sm.review_time, sm.update_time, sm.create_time) DESC,
                        sm.id DESC
           ) AS rn
    FROM student_material sm
    JOIN material_type mt
      ON mt.id = sm.material_type_id
    LEFT JOIN tmp_latest_material_review lmr
           ON lmr.student_material_id = sm.id
    WHERE sm.required_flag = 1
      AND (sm.material_status = 'REJECTED' OR lmr.review_status = 'REJECTED')
) ranked
WHERE ranked.rn = 1;

DROP TEMPORARY TABLE IF EXISTS tmp_item_rollup;
CREATE TEMPORARY TABLE tmp_item_rollup (
    student_id BIGINT NOT NULL PRIMARY KEY,
    required_total INT NOT NULL,
    required_issued_total INT NOT NULL
);

INSERT INTO tmp_item_rollup (student_id, required_total, required_issued_total)
SELECT iir.student_id,
       SUM(CASE WHEN iit.default_required = 1 THEN 1 ELSE 0 END) AS required_total,
       SUM(CASE
               WHEN iit.default_required = 1 AND iir.issue_status = 'ISSUED'
               THEN 1 ELSE 0
           END) AS required_issued_total
FROM item_issue_record iir
JOIN issued_item_type iit
  ON iit.id = iir.item_type_id
 AND iit.deleted = 0
GROUP BY iir.student_id;

DROP TEMPORARY TABLE IF EXISTS tmp_checkin_expected;
CREATE TEMPORARY TABLE tmp_checkin_expected (
    id BIGINT NOT NULL PRIMARY KEY,
    student_id BIGINT NOT NULL,
    material_completed_expected TINYINT NOT NULL,
    abnormal_flag_expected TINYINT NOT NULL,
    abnormal_reason_expected VARCHAR(255) NULL,
    items_issued_expected TINYINT NOT NULL
);

INSERT INTO tmp_checkin_expected (
    id,
    student_id,
    material_completed_expected,
    abnormal_flag_expected,
    abnormal_reason_expected,
    items_issued_expected
)
SELECT cs.id,
       cs.student_id,
       CASE
           WHEN COALESCE(mr.required_total, 0) = 0
                OR COALESCE(mr.required_approved_total, 0) = COALESCE(mr.required_total, 0)
           THEN 1 ELSE 0
       END AS material_completed_expected,
       CASE
           WHEN COALESCE(mr.abnormal_total, 0) > 0 THEN 1 ELSE 0
       END AS abnormal_flag_expected,
       CASE
           WHEN COALESCE(mr.abnormal_total, 0) > 0 THEN lar.abnormal_reason
           ELSE NULL
       END AS abnormal_reason_expected,
       CASE
           WHEN COALESCE(ir.required_total, 0) = 0
                OR COALESCE(ir.required_issued_total, 0) = COALESCE(ir.required_total, 0)
           THEN 1 ELSE 0
       END AS items_issued_expected
FROM checkin_status cs
LEFT JOIN tmp_material_rollup mr
       ON mr.student_id = cs.student_id
LEFT JOIN tmp_latest_abnormal_reason lar
       ON lar.student_id = cs.student_id
LEFT JOIN tmp_item_rollup ir
       ON ir.student_id = cs.student_id;

UPDATE checkin_status cs
JOIN tmp_checkin_expected expected
  ON expected.id = cs.id
SET cs.material_completed = expected.material_completed_expected,
    cs.material_completed_time = CASE
        WHEN expected.material_completed_expected = 1 THEN cs.material_completed_time
        ELSE NULL
    END,
    cs.material_operator_id = CASE
        WHEN expected.material_completed_expected = 1 THEN cs.material_operator_id
        ELSE NULL
    END,
    cs.abnormal_flag = expected.abnormal_flag_expected,
    cs.abnormal_reason = expected.abnormal_reason_expected,
    cs.items_issued = expected.items_issued_expected,
    cs.items_issued_time = CASE
        WHEN expected.items_issued_expected = 1 THEN cs.items_issued_time
        ELSE NULL
    END,
    cs.items_operator_id = CASE
        WHEN expected.items_issued_expected = 1 THEN cs.items_operator_id
        ELSE NULL
    END,
    cs.final_checked = CASE
        WHEN cs.info_completed = 1
         AND expected.material_completed_expected = 1
         AND cs.paid = 1
         AND cs.registered = 1
         AND expected.items_issued_expected = 1
         AND expected.abnormal_flag_expected = 0
        THEN cs.final_checked
        ELSE 0
    END,
    cs.final_checked_time = CASE
        WHEN cs.info_completed = 1
         AND expected.material_completed_expected = 1
         AND cs.paid = 1
         AND cs.registered = 1
         AND expected.items_issued_expected = 1
         AND expected.abnormal_flag_expected = 0
         AND cs.final_checked = 1
        THEN cs.final_checked_time
        ELSE NULL
    END,
    cs.final_operator_id = CASE
        WHEN cs.info_completed = 1
         AND expected.material_completed_expected = 1
         AND cs.paid = 1
         AND cs.registered = 1
         AND expected.items_issued_expected = 1
         AND expected.abnormal_flag_expected = 0
         AND cs.final_checked = 1
        THEN cs.final_operator_id
        ELSE NULL
    END,
    cs.current_step = CASE
        WHEN expected.abnormal_flag_expected = 1 THEN 'ABNORMAL'
        WHEN cs.info_completed = 1
         AND expected.material_completed_expected = 1
         AND cs.paid = 1
         AND cs.registered = 1
         AND expected.items_issued_expected = 1
         AND expected.abnormal_flag_expected = 0
         AND cs.final_checked = 1
        THEN 'FINISHED'
        WHEN expected.items_issued_expected = 1 THEN 'ITEMS_ISSUED'
        WHEN cs.registered = 1 THEN 'REGISTERED'
        WHEN cs.paid = 1 THEN 'PAID'
        WHEN expected.material_completed_expected = 1 THEN 'MATERIAL_COMPLETED'
        WHEN cs.info_completed = 1 THEN 'INFO_COMPLETED'
        ELSE 'NOT_STARTED'
    END,
    cs.update_time = NOW()
WHERE cs.material_completed <> expected.material_completed_expected
   OR cs.abnormal_flag <> expected.abnormal_flag_expected
   OR NOT (
       (cs.abnormal_reason IS NULL AND expected.abnormal_reason_expected IS NULL)
       OR cs.abnormal_reason = expected.abnormal_reason_expected
   )
   OR cs.items_issued <> expected.items_issued_expected
   OR cs.final_checked <> CASE
       WHEN cs.info_completed = 1
        AND expected.material_completed_expected = 1
        AND cs.paid = 1
        AND cs.registered = 1
        AND expected.items_issued_expected = 1
        AND expected.abnormal_flag_expected = 0
       THEN cs.final_checked
       ELSE 0
   END
   OR cs.current_step <> CASE
       WHEN expected.abnormal_flag_expected = 1 THEN 'ABNORMAL'
       WHEN cs.info_completed = 1
        AND expected.material_completed_expected = 1
        AND cs.paid = 1
        AND cs.registered = 1
        AND expected.items_issued_expected = 1
        AND expected.abnormal_flag_expected = 0
        AND cs.final_checked = 1
       THEN 'FINISHED'
       WHEN expected.items_issued_expected = 1 THEN 'ITEMS_ISSUED'
       WHEN cs.registered = 1 THEN 'REGISTERED'
       WHEN cs.paid = 1 THEN 'PAID'
       WHEN expected.material_completed_expected = 1 THEN 'MATERIAL_COMPLETED'
       WHEN cs.info_completed = 1 THEN 'INFO_COMPLETED'
       ELSE 'NOT_STARTED'
   END
   OR (expected.material_completed_expected = 0 AND (cs.material_completed_time IS NOT NULL OR cs.material_operator_id IS NOT NULL))
   OR (expected.items_issued_expected = 0 AND (cs.items_issued_time IS NOT NULL OR cs.items_operator_id IS NOT NULL))
   OR (
       NOT (
           cs.info_completed = 1
           AND expected.material_completed_expected = 1
           AND cs.paid = 1
           AND cs.registered = 1
           AND expected.items_issued_expected = 1
           AND expected.abnormal_flag_expected = 0
           AND cs.final_checked = 1
       )
       AND (cs.final_checked_time IS NOT NULL OR cs.final_operator_id IS NOT NULL)
   );

DROP TEMPORARY TABLE IF EXISTS tmp_checkin_expected;
DROP TEMPORARY TABLE IF EXISTS tmp_item_rollup;
DROP TEMPORARY TABLE IF EXISTS tmp_latest_abnormal_reason;
DROP TEMPORARY TABLE IF EXISTS tmp_material_rollup;
DROP TEMPORARY TABLE IF EXISTS tmp_latest_material_review;

COMMIT;
