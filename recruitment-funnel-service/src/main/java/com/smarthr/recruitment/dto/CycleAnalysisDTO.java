package com.smarthr.recruitment.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CycleAnalysisDTO {
    private Double averageCycleDays;
    private Double averageCostPerHire;
    private Integer totalHires;
    private Integer fastestCycleDays;
    private Integer slowestCycleDays;
    private Map<String, Double> stageBreakdown;
}