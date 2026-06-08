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

    // Static dimension metadata — keeps labels & weights in one place for analytics.
    private static final List<String> DIMENSION_CODES = List.of(
            "workEnvironment", "management", "compensation", "workLifeBalance", "careerGrowth");
    private static final Map<String, String> DIMENSION_LABELS = Map.of(
            "workEnvironment", "Work Environment",
            "management", "Management",
            "compensation", "Compensation",
            "workLifeBalance", "Work-Life Balance",
            "careerGrowth", "Career Growth");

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
        survey.setDepartment(request.getDepartment());

        // For anonymous surveys, don't store employee name
        if (Boolean.TRUE.equals(request.getIsAnonymous())) {
            survey.setEmployeeName("Anonymous");
        }

        surveyRepository.insert(survey);
        log.info("Submitted satisfaction survey for employee {}", request.getEmployeeId());

        // Persist per-question responses (previously orphaned table — wired up in this change).
        if (request.getQuestionResponses() != null && !request.getQuestionResponses().isEmpty()) {
            for (SurveyQuestionResponse q : request.getQuestionResponses()) {
                SurveyResponse row = new SurveyResponse();
                row.setSurveyId(survey.getId());
                row.setQuestionCode(q.getQuestionCode());
                row.setQuestionText(q.getQuestionText());
                row.setScore(q.getScore());
                row.setAnswer(q.getAnswer());
                row.setSubmittedAt(LocalDateTime.now());
                responseRepository.insert(row);
            }
            log.info("Persisted {} per-question responses for survey {}",
                    request.getQuestionResponses().size(), survey.getId());
        }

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

    /** Returns surveys flagged anonymous only — wired up to use the existing mapper method. */
    public List<SurveyDTO> getAnonymousSurveys() {
        return surveyRepository.findAnonymousSurveys().stream()
                .map(this::toSurveyDTO)
                .collect(Collectors.toList());
    }

    /** Returns the average overall score for a category, or null when there is no data. */
    public Double getAverageScoreByCategory(String category) {
        return surveyRepository.findAverageScoreByCategory(category);
    }

    // ==================== Per-Question Responses ====================

    /** All per-question answers attached to a single survey. */
    public List<SurveyResponseDto> getSurveyResponses(Long surveyId) {
        return responseRepository.findBySurveyId(surveyId).stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    // ==================== Satisfaction Trend Analysis ====================

    public SatisfactionTrendDTO getSatisfactionTrend(String category, int months) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(months);

        List<SatisfactionSurvey> surveys = surveyRepository.findByDateRange(startDate, endDate);

        if (surveys.isEmpty()) {
            SatisfactionTrendDTO empty = new SatisfactionTrendDTO();
            empty.setTotalResponses(0);
            return empty;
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

    /**
     * Rank dimensions by average score across all surveys in the period.
     * Returns at most 5 dimensions, sorted highest to lowest. Empty list when no data.
     */
    public List<TopDimensionDto> getTopAndBottomDimensions(LocalDate startDate, LocalDate endDate) {
        List<SatisfactionSurvey> surveys = surveyRepository.findByDateRange(startDate, endDate);
        if (surveys.isEmpty()) {
            return List.of();
        }

        List<TopDimensionDto> result = new ArrayList<>();
        for (int i = 0; i < DIMENSION_CODES.size(); i++) {
            String code = DIMENSION_CODES.get(i);
            double avg = calculateDimensionAvg(surveys, dimensionGetter(code));
            TopDimensionDto dto = new TopDimensionDto();
            dto.setDimensionCode(code);
            dto.setLabel(DIMENSION_LABELS.getOrDefault(code, code));
            dto.setAverageScore(avg);
            dto.setTrend("STABLE");
            result.add(dto);
        }

        result.sort(Comparator.comparingDouble(
                (TopDimensionDto d) -> d.getAverageScore() == null ? 0.0 : d.getAverageScore()).reversed());

        for (int i = 0; i < result.size(); i++) {
            result.get(i).setRank(i);
        }
        return result;
    }

    private java.util.function.Function<SatisfactionSurvey, Integer> dimensionGetter(String code) {
        switch (code) {
            case "workEnvironment":  return SatisfactionSurvey::getWorkEnvironmentScore;
            case "management":       return SatisfactionSurvey::getManagementScore;
            case "compensation":     return SatisfactionSurvey::getCompensationScore;
            case "workLifeBalance":  return SatisfactionSurvey::getWorkLifeBalanceScore;
            case "careerGrowth":     return SatisfactionSurvey::getCareerGrowthScore;
            default:                 return SatisfactionSurvey::getOverallScore;
        }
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

    /** Delegates to repository.countByRiskLevel — wires up the previously orphaned mapper method. */
    public Long countByRiskLevel(String riskLevel) {
        return riskRepository.countByRiskLevel(riskLevel);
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

    // ==================== Department Satisfaction Analytics ====================

    /**
     * Aggregated satisfaction metrics for a single department over a date range.
     * Uses DepartmentSatisfactionDto (which was previously orphaned).
     */
    public DepartmentSatisfactionDto getDepartmentSatisfaction(String department,
                                                              LocalDate startDate,
                                                              LocalDate endDate) {
        List<SatisfactionSurvey> surveys = surveyRepository.findByDepartmentAndDateRange(
                department, startDate, endDate);

        DepartmentSatisfactionDto dto = new DepartmentSatisfactionDto();
        dto.setDepartment(department);
        dto.setTotalSurveys((long) surveys.size());

        if (surveys.isEmpty()) {
            dto.setGrade("F");
            dto.setCategory("POOR");
            return dto;
        }

        double overall = calculateDimensionAvg(surveys, SatisfactionSurvey::getOverallScore);
        double we      = calculateDimensionAvg(surveys, SatisfactionSurvey::getWorkEnvironmentScore);
        double mgmt    = calculateDimensionAvg(surveys, SatisfactionSurvey::getManagementScore);
        double comp    = calculateDimensionAvg(surveys, SatisfactionSurvey::getCompensationScore);
        double wlb     = calculateDimensionAvg(surveys, SatisfactionSurvey::getWorkLifeBalanceScore);
        double cg      = calculateDimensionAvg(surveys, SatisfactionSurvey::getCareerGrowthScore);

        dto.setAverageOverallScore(overall);
        dto.setAverageWorkEnvironment(we);
        dto.setAverageManagement(mgmt);
        dto.setAverageCompensation(comp);
        dto.setAverageWorkLifeBalance(wlb);
        dto.setAverageCareerGrowth(cg);
        dto.setGrade(gradeFor(overall));
        dto.setCategory(bucketFor(overall));
        dto.setEngagementScore(engagementScoreFor(surveys));

        Map<Integer, Long> distribution = surveys.stream()
                .filter(s -> s.getOverallScore() != null)
                .collect(Collectors.groupingBy(
                        SatisfactionSurvey::getOverallScore,
                        LinkedHashMap::new,
                        Collectors.counting()));
        dto.setScoreDistribution(distribution);
        return dto;
    }

    /**
     * Returns one row per known department with totals & average overall score.
     * Lets HR roll up satisfaction across the whole company in a single call.
     */
    public List<DepartmentSatisfactionDto> listDepartmentSatisfactionRollup() {
        List<String> departments = surveyRepository.listDistinctDepartments();
        List<DepartmentSatisfactionDto> result = new ArrayList<>();
        for (String dept : departments) {
            DepartmentSatisfactionDto dto = new DepartmentSatisfactionDto();
            dto.setDepartment(dept);
            dto.setTotalSurveys(surveyRepository.countByDepartment(dept));
            dto.setAverageOverallScore(surveyRepository.findByDepartmentAvgScore(dept));
            if (dto.getAverageOverallScore() != null) {
                dto.setGrade(gradeFor(dto.getAverageOverallScore()));
                dto.setCategory(bucketFor(dto.getAverageOverallScore()));
            }
            result.add(dto);
        }
        result.sort(Comparator.comparing(
                (DepartmentSatisfactionDto d) -> d.getAverageOverallScore() == null ? 0.0 : d.getAverageOverallScore(),
                Comparator.reverseOrder()));
        return result;
    }

    // ==================== Per-Question Analytics ====================

    /**
     * Engagement-style analytics for a single question: average, promoters,
     * detractors and a delta between the recent window and the prior window.
     */
    public QuestionAnalysisDto getQuestionAnalytics(String questionCode,
                                                    LocalDate overallStart, LocalDate overallEnd,
                                                    LocalDate recentStart) {
        QuestionAnalysisDto dto = new QuestionAnalysisDto();
        dto.setQuestionCode(questionCode);

        // Pull the most recent response row to surface question text (best-effort).
        List<SurveyResponse> latest = responseRepository.findByQuestionCode(questionCode);
        if (!latest.isEmpty()) {
            dto.setQuestionText(latest.get(0).getQuestionText());
        }

        dto.setTotalResponses(responseRepository.countByQuestionCode(questionCode));
        dto.setAverageScore(responseRepository.averageScoreByQuestionCode(questionCode));
        dto.setPromoters(responseRepository.countPromoters(questionCode));
        dto.setDetractors(responseRepository.countDetractors(questionCode));

        long total = dto.getTotalResponses() == null ? 0L : dto.getTotalResponses();
        if (total > 0) {
            long promoters = dto.getPromoters() == null ? 0L : dto.getPromoters();
            long detractors = dto.getDetractors() == null ? 0L : dto.getDetractors();
            dto.setEngagementScore(((double) (promoters - detractors)) / total * 100.0);
        }

        // Trend delta: average in [recentStart, overallEnd] minus average in [overallStart, recentStart)
        if (overallStart != null && overallEnd != null && recentStart != null) {
            Double recentAvg = responseRepository.averageScoreByQuestionCodeAndDateRange(
                    questionCode, recentStart, overallEnd);
            Double priorAvg = responseRepository.averageScoreByQuestionCodeAndDateRange(
                    questionCode, overallStart, recentStart.minusDays(1));
            if (recentAvg != null && priorAvg != null) {
                dto.setTrendDelta(recentAvg - priorAvg);
            }
        }
        return dto;
    }

    // ==================== helpers ====================

    private String gradeFor(double avg) {
        if (avg >= 4.5) return "A";
        if (avg >= 3.5) return "B";
        if (avg >= 2.5) return "C";
        if (avg >= 1.5) return "D";
        return "F";
    }

    private String bucketFor(double avg) {
        if (avg >= 4.0) return "EXCELLENT";
        if (avg >= 3.0) return "GOOD";
        if (avg >= 2.0) return "FAIR";
        return "POOR";
    }

    private double engagementScoreFor(List<SatisfactionSurvey> surveys) {
        long promoters = surveys.stream()
                .filter(s -> s.getOverallScore() != null && s.getOverallScore() >= 4)
                .count();
        long detractors = surveys.stream()
                .filter(s -> s.getOverallScore() != null && s.getOverallScore() <= 2)
                .count();
        if (surveys.isEmpty()) return 0.0;
        return ((double) (promoters - detractors)) / surveys.size() * 100.0;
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

    private SurveyResponseDto toResponseDTO(SurveyResponse r) {
        SurveyResponseDto dto = new SurveyResponseDto();
        dto.setId(r.getId());
        dto.setSurveyId(r.getSurveyId());
        dto.setQuestionCode(r.getQuestionCode());
        dto.setQuestionText(r.getQuestionText());
        dto.setScore(r.getScore());
        dto.setAnswer(r.getAnswer());
        dto.setSubmittedAt(r.getSubmittedAt());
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