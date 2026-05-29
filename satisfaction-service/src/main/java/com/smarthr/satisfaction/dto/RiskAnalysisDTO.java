package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.util.List;

@Data
public class RiskAnalysisDTO {
    private Integer highRiskCount;
    private Integer mediumRiskCount;
    private Integer lowRiskCount;
    private Double averageRiskScore;
    private List<TurnoverRiskDTO> criticalRisks;
    private List<String> commonRiskFactors;
    private List<String> recommendedActions;
}