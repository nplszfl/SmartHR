package com.smarthr.satisfaction.service;

import com.smarthr.common.dto.PageResponse;
import com.smarthr.common.exception.BusinessException;
import com.smarthr.satisfaction.dto.*;
import com.smarthr.satisfaction.model.SatisfactionSurvey;
import com.smarthr.satisfaction.model.SurveyResponse;
import com.smarthr.satisfaction.model.TurnoverRisk;
import com.smarthr.satisfaction.repository.SatisfactionSurveyRepository;
import com.smarthr.satisfaction.repository.SurveyResponseRepository;
import com.smarthr.satisfaction.repository.TurnoverRiskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SatisfactionService {

    private final SatisfactionSurveyRepository surveyRepository;
    private final TurnoverRiskRepository riskRepository;
    private final SurveyResponseRepository responseRepository;

    // ==================== Survey Management ====================

    @Transactional
    public SurveyDTO submitSurvey(SurveyRequest request) {
        SatisfactionSurvey survey = new SatisfactionSurvey();
        survey.setEmployeeId(request.getEmployeeId());
        survey.setOverallScore(request.getOverallScore());
        survey.setWorkEnvironmentScore(request.getWorkEnvironmentScore());
        survey.setManagementScore(request.getManagementScore());
        survey.setCompensationScore(request.getCompensationScore());
        survey.setWorkLifeBalanceScore(request.getWorkLifeBalanceScore());
        survey.setCareerGrowthScore(request.getCareerGrowthScore());
        survey.setComments(request.getComments());
        survey.setCategory(request.getCategory());
        survey.setSurveyDate(LocalDate.now());
        survey.setSubmittedAt(LocalDateTime.now());
        survey.setIsAnonymous(request.getIsAnonymous());
        
        // For anonymous surveys, don't store employee name
        if (request.getIsAnonymous()) {
            survey.setEmployeeName("Anonymous");
        }
        
        surveyRepository.insert(survey);
        log.info("Submitted satisfaction survey for employee {}", request.getEmployeeId());
        
        // Trigger turnover risk assessment if score is low
        if (request.getOverallScore() != null && request.getOverallScore() <= 2) {
            assessTurnoverRisk(request.getEmployeeId());
        }
        
        return toSurveyDTO(survey);
    }

    public SurveyDTO getSurveyById(Long id) {
        SatisfactionSurvey survey = surveyRepository.selectById(id);
        if (survey == null) {
            throw new BusinessException(404, "Survey not found");
        }
        return toSurveyDTO(survey);
    }

    public List<SurveyDTO> getSurveysByEmployee(Long employeeId) {
        return surveyRepository.findByEmployeeId(employeeId)
                .stream().map(this::toSurveyDTO).collect(Collectors.toList());
    }

    public PageResponse<SurveyDTO> getSurveysByCategory(String category, int page, int size) {
        List<SatisfactionSurvey> surveys = surveyRepository.findByCategory(category);
        int total = surveys.size();
        int start = (page - 1) * size;
        int end = Math.min(start + size, total);
        
        List<SurveyDTO> dtos = surveys.subList(start, Math.min(end, total))
                .stream().map(this::toSurveyDTO).collect(Collectors.toList());
        
        return PageResponse.of((long) total, page, size, dtos);
    }

    public List<SurveyDTO> getRecentSurveys(int limit) {
        return surveyRepository.selectList(null).stream()
                .sorted(Comparator.comparing(SatisfactionSurvey::getSubmittedAt).reversed())
                .limit(limit)
                .map(this::toSurveyDTO)
                .collect(Collectors.toList());
    }

    // ==================== Satisfaction Trend Analysis ====================

    public SatisfactionTrendDTO getSatisfactionTrend(String category, int months) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(months);
        
        List<SatisfactionSurvey> surveys = surveyRepository.findByDateRange(startDate, endDate);
        
        if (surveys.isEmpty()) {
            return new SatisfactionTrendDTO();
        }
        
        // Calculate overall average
        double avgScore = surveys.stream()
                .filter(s -> s.getOverallScore() != null)
                .mapToInt(SatisfactionSurvey::getOverallScore)
                .average()
                .orElse(0.0);
        
        // Calculate dimension averages
        Map<String, Double> dimensionAverages = new HashMap<>();
        dimensionAverages.put("workEnvironment", calculateDimensionAvg(surveys, SatisfactionSurvey::getWorkEnvironmentScore));
        dimensionAverages.put("management", calculateDimensionAvg(surveys, SatisfactionSurvey::getManagementScore));
        dimensionAverages.put("compensation", calculateDimensionAvg(surveys, SatisfactionSurvey::getCompensationScore));
        dimensionAverages.put("workLifeBalance", calculateDimensionAvg(surveys, SatisfactionSurvey::getWorkLifeBalanceScore));
        dimensionAverages.put("careerGrowth", calculateDimensionAvg(surveys, SatisfactionSurvey::getCareerGrowthScore));
        
        // Calculate score distribution
        Map<Integer, Long> scoreCounts = surveys.stream()
                .filter(s -> s.getOverallScore() != null)
                .collect(Collectors.groupingBy(SatisfactionSurvey::getOverallScore, Collectors.counting()));
        
        List<SatisfactionTrendDTO.ScoreDistribution> distribution = scoreCounts.entrySet().stream()
                .map(e -> {
                    SatisfactionTrendDTO.ScoreDistribution sd = new SatisfactionTrendDTO.ScoreDistribution();
                    sd.setScore(e.getKey());
                    sd.setCount(e.getValue());
                    sd.setPercentage((double) e.getValue() / surveys.size() * 100);
                    return sd;
                })
                .sorted(Comparator.comparing(SatisfactionTrendDTO.ScoreDistribution::getScore))
                .collect(Collectors.toList());
        
        // Determine trend by comparing first half vs second half
        String trend = determineTrend(surveys);
        double scoreChange = calculateScoreChange(surveys);
        
        SatisfactionTrendDTO result = new SatisfactionTrendDTO();
        result.setAverageScore(avgScore);
        result.setScoreChange(scoreChange);
        result.setTrend(trend);
        result.setTotalResponses(surveys.size());
        result.setDimensionAverages(dimensionAverages);
        result.setScoreDistribution(distribution);
        
        return result;
    }

    private double calculateDimensionAvg(List<SatisfactionSurvey> surveys, java.util.function.Function<SatisfactionSurvey, Integer> getter) {
        return surveys.stream()
                .filter(s -> getter.apply(s) != null)
                .mapToInt(getter::apply)
                .average()
                .orElse(0.0);
    }

    private String determineTrend(List<SatisfactionSurvey> surveys) {
        if (surveys.size() < 2) return "stable";
        
        List<SatisfactionSurvey> sorted = surveys.stream()
                .sorted(Comparator.comparing(SatisfactionSurvey::getSurveyDate))
                .collect(Collectors.toList());
        
        int midpoint = sorted.size() / 2;
        double firstHalfAvg = sorted.subList(0, midpoint).stream()
                .filter(s -> s.getOverallScore() != null)
                .mapToInt(SatisfactionSurvey::getOverallScore)
                .average()
                .orElse(0.0);
        double secondHalfAvg = sorted.subList(midpoint, sorted.size()).stream()
                .filter(s -> s.getOverallScore() != null)
                .mapToInt(SatisfactionSurvey::getOverallScore)
                .average()
                .orElse(0.0);
        
        if (secondHalfAvg - firstHalfAvg > 0.2) return "improving";
        if (firstHalfAvg - secondHalfAvg > 0.2) return "declining";
        return "stable";
    }

    private double calculateScoreChange(List<SatisfactionSurvey> surveys) {
        if (surveys.size() < 2) return 0.0;
        
        List<SatisfactionSurvey> sorted = surveys.stream()
                .sorted(Comparator.comparing(SatisfactionSurvey::getSurveyDate))
                .collect(Collectors.toList());
        
        double first = sorted.get(0).getOverallScore();
        double last = sorted.get(sorted.size() - 1).getOverallScore();
        return last - first;
    }

    // ==================== Turnover Risk Assessment ====================

    @Transactional
    public TurnoverRiskDTO assessTurnoverRisk(Long employeeId) {
        // This would normally pull data from employee service
        // For now, create a risk assessment based on survey data
        
        List<SatisfactionSurvey> surveys = surveyRepository.findByEmployeeId(employeeId);
        TurnoverRisk risk = new TurnoverRisk();
        risk.setEmployeeId(employeeId);
        risk.setAssessmentDate(LocalDate.now());
        
        if (surveys.isEmpty()) {
            risk.setRiskLevel("medium");
            risk.setSatisfactionScore(3);
            risk.setRecommendation("Insufficient data for accurate assessment");
        } else {
            double avgScore = surveys.stream()
                    .filter(s -> s.getOverallScore() != null)
                    .mapToInt(SatisfactionSurvey::getOverallScore)
                    .average()
                    .orElse(3.0);
            
            risk.setSatisfactionScore((int) avgScore);
            risk.setRiskLevel(determineRiskLevel(avgScore));
            risk.setRecommendation(generateRecommendation(avgScore));
        }
        
        risk.setNextReviewDate(LocalDate.now().plusMonths(1));
        riskRepository.insert(risk);
        
        log.info("Assessed turnover risk for employee {}: {}", employeeId, risk.getRiskLevel());
        return toRiskDTO(risk);
    }

    private String determineRiskLevel(double satisfactionScore) {
        if (satisfactionScore >= 4.5) return "low";
        if (satisfactionScore >= 3.5) return "medium";
        if (satisfactionScore >= 2.5) return "high";
        return "critical";
    }

    private String generateRecommendation(double satisfactionScore) {
        if (satisfactionScore >= 4.0) {
            return "Continue current engagement strategies";
        } else if (satisfactionScore >= 3.0) {
            return "Schedule 1-on-1 meeting to discuss concerns";
        } else if (satisfactionScore >= 2.0) {
            return "Consider compensation review and career development plan";
        } else {
            return "Immediate manager intervention and HR consultation recommended";
        }
    }

    public RiskAnalysisDTO getRiskAnalysis() {
        List<TurnoverRisk> allRisks = riskRepository.selectList(null);
        List<TurnoverRisk> highRisks = riskRepository.findHighRisk();
        
        RiskAnalysisDTO analysis = new RiskAnalysisDTO();
        analysis.setHighRiskCount((int) allRisks.stream().filter(r -> "high".equals(r.getRiskLevel()) || "critical".equals(r.getRiskLevel())).count());
        analysis.setMediumRiskCount((int) allRisks.stream().filter(r -> "medium".equals(r.getRiskLevel())).count());
        analysis.setLowRiskCount((int) allRisks.stream().filter(r -> "low".equals(r.getRiskLevel())).count());
        
        if (!allRisks.isEmpty()) {
            double avgRisk = allRisks.stream()
                    .filter(r -> r.getSatisfactionScore() != null)
                    .mapToInt(TurnoverRisk::getSatisfactionScore)
                    .average()
                    .orElse(3.0);
            analysis.setAverageRiskScore(5.0 - avgRisk); // Invert so higher = more risk
        }
        
        analysis.setCriticalRisks(highRisks.stream().limit(10).map(this::toRiskDTO).collect(Collectors.toList()));
        
        // Common risk factors
        analysis.setCommonRiskFactors(List.of(
                "Low satisfaction scores",
                "Extended tenure without promotion",
                "Recent management changes",
                "Below-market compensation"
        ));
        
        // Recommended actions
        analysis.setRecommendedActions(List.of(
                "Review compensation benchmarks",
                "Implement regular feedback sessions",
                "Create career development plans",
                "Recognize high performers"
        ));
        
        return analysis;
    }

    public List<TurnoverRiskDTO> getEmployeesByRiskLevel(String riskLevel) {
        return riskRepository.findByRiskLevel(riskLevel)
                .stream().map(this::toRiskDTO).collect(Collectors.toList());
    }

    public List<TurnoverRiskDTO> getCriticalRisks() {
        return riskRepository.findHighRisk()
                .stream().map(this::toRiskDTO).collect(Collectors.toList());
    }

    @Transactional
    public TurnoverRiskDTO updateRiskReview(Long id, String recommendation, LocalDate nextReviewDate) {
        TurnoverRisk risk = riskRepository.selectById(id);
        if (risk == null) {
            throw new BusinessException(404, "Risk record not found");
        }
        
        risk.setRecommendation(recommendation);
        risk.setNextReviewDate(nextReviewDate);
        riskRepository.updateById(risk);
        
        log.info("Updated risk review for record {}", id);
        return toRiskDTO(risk);
    }

    // ==================== Survey Statistics ====================

    public Map<String, Object> getSurveyStatistics(String category, LocalDate startDate, LocalDate endDate) {
        Map<String, Object> stats = new HashMap<>();
        
        List<SatisfactionSurvey> surveys = surveyRepository.findByDateRange(startDate, endDate);
        
        stats.put("totalResponses", surveys.size());
        stats.put("averageOverallScore", calculateDimensionAvg(surveys, SatisfactionSurvey::getOverallScore));
        stats.put("averageWorkEnvironment", calculateDimensionAvg(surveys, SatisfactionSurvey::getWorkEnvironmentScore));
        stats.put("averageManagement", calculateDimensionAvg(surveys, SatisfactionSurvey::getManagementScore));
        stats.put("averageCompensation", calculateDimensionAvg(surveys, SatisfactionSurvey::getCompensationScore));
        stats.put("averageWorkLifeBalance", calculateDimensionAvg(surveys, SatisfactionSurvey::getWorkLifeBalanceScore));
        stats.put("averageCareerGrowth", calculateDimensionAvg(surveys, SatisfactionSurvey::getCareerGrowthScore));
        
        // Response rate calculation (assuming total employees)
        stats.put("responseRate", surveys.size() * 100.0 / 100); // Placeholder
        
        return stats;
    }

    // ==================== DTO Converters ====================

    private SurveyDTO toSurveyDTO(SatisfactionSurvey survey) {
        SurveyDTO dto = new SurveyDTO();
        dto.setId(survey.getId());
        dto.setEmployeeId(survey.getEmployeeId());
        dto.setEmployeeName(survey.getEmployeeName());
        dto.setOverallScore(survey.getOverallScore());
        dto.setWorkEnvironmentScore(survey.getWorkEnvironmentScore());
        dto.setManagementScore(survey.getManagementScore());
        dto.setCompensationScore(survey.getCompensationScore());
        dto.setWorkLifeBalanceScore(survey.getWorkLifeBalanceScore());
        dto.setCareerGrowthScore(survey.getCareerGrowthScore());
        dto.setComments(survey.getComments());
        dto.setCategory(survey.getCategory());
        dto.setSurveyDate(survey.getSurveyDate());
        dto.setSubmittedAt(survey.getSubmittedAt());
        dto.setIsAnonymous(survey.getIsAnonymous());
        return dto;
    }

    private TurnoverRiskDTO toRiskDTO(TurnoverRisk risk) {
        TurnoverRiskDTO dto = new TurnoverRiskDTO();
        dto.setId(risk.getId());
        dto.setEmployeeId(risk.getEmployeeId());
        dto.setRiskLevel(risk.getRiskLevel());
        dto.setSatisfactionScore(risk.getSatisfactionScore());
        dto.setTenureMonths(risk.getTenureMonths());
        dto.setLastPromotionMonths(risk.getLastPromotionMonths());
        dto.setPerformanceRating(risk.getPerformanceRating());
        dto.setManagerChangeCount(risk.getManagerChangeCount());
        dto.setSalaryAdjustmentPercent(risk.getSalaryAdjustmentPercent());
        dto.setRiskFactors(risk.getRiskFactors());
        dto.setAssessmentDate(risk.getAssessmentDate());
        dto.setRecommendation(risk.getRecommendation());
        dto.setNextReviewDate(risk.getNextReviewDate());
        return dto;
    }
}