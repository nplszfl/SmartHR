package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.io.Serializable;

/**
 * A single ranked dimension score (e.g. "WorkEnvironment" = 4.2).
 * Used by getTopAndBottomDimensions.
 */
@Data
public class TopDimensionDto implements Serializable {
    /** Code such as "workEnvironment", "management", "compensation". */
    private String dimensionCode;
    /** Human readable label. */
    private String label;
    /** Average score on 1-5 scale. */
    private Double averageScore;
    /** 0-based rank within the returned list. */
    private Integer rank;
    /** IMPROVING / DECLINING / STABLE — based on prior period delta. */
    private String trend;
}
