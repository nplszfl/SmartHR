package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class SatisfactionTrendDTO {
    private Double averageScore;
    private Double scoreChange;
    private String trend; // improving, declining, stable
    private Integer totalResponses;
    private Integer responseRate;
    private Map<String, Double> dimensionAverages;
    private List<ScoreDistribution> scoreDistribution;

    @Data
    public static class ScoreDistribution {
        private Integer score;
        private Long count;
        private Double percentage;
    }
}