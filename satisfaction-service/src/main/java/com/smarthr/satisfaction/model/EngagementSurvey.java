package com.smarthr.satisfaction.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * Single dimensional engagement survey entry.
 *
 * One row = one employee's score on one dimension for one period. This row-level
 * model lets us recompute composite scores / rankings / trends on demand without
 * losing the granular signal. The {@code dimension} field is persisted as the
 * enum name (string) so reports stay self-documenting.
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("engagement_survey")
public class EngagementSurvey extends BaseEntity {
    /** The employee being surveyed. */
    private Long employeeId;
    /** Period identifier, e.g. "2026-Q1" or "2026-06". Free-form to keep it flexible. */
    private String period;
    /** Which engagement dimension the score belongs to (enum name). */
    private String dimension;
    /** Raw 1-10 score given by the employee for this dimension. */
    private Integer score;
    /** Optional free-form comment. */
    private String comment;
    /** Owning department id — denormalised so per-department analytics is O(1) lookup. */
    private Long departmentId;
    /** Human-readable department name (snapshot at submission time). */
    private String department;
    /** Submission timestamp (mirrors createTime but kept explicit for query ergonomics). */
    private LocalDateTime createdAt;
}