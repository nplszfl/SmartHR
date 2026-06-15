package com.smarthr.satisfaction.controller;

import com.smarthr.common.dto.ApiResponse;
import com.smarthr.satisfaction.dto.DimensionRankingDto;
import com.smarthr.satisfaction.dto.EngagementScoreDto;
import com.smarthr.satisfaction.dto.EngagementSurveyRequest;
import com.smarthr.satisfaction.dto.EngagementTrendDto;
import com.smarthr.satisfaction.model.EngagementSurvey;
import com.smarthr.satisfaction.service.EngagementAnalysisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API for the employee engagement multi-dimensional analysis feature.
 *
 * Five endpoints — one ingestion + four analytics — matching the URLs requested by HR:
 *   POST /api/engagement/survey
 *   GET  /api/engagement/employee/{employeeId}/score
 *   GET  /api/engagement/department/{departmentId}/dimension-ranking
 *   GET  /api/engagement/at-risk
 *   GET  /api/engagement/department/{departmentId}/trend
 */
@RestController
@RequestMapping("/api/engagement")
@RequiredArgsConstructor
public class EngagementController {

    private final EngagementAnalysisService engagementService;

    @PostMapping("/survey")
    public ApiResponse<EngagementSurvey> recordSurvey(@Valid @RequestBody EngagementSurveyRequest request) {
        return ApiResponse.success(engagementService.recordSurvey(request));
    }

    @GetMapping("/employee/{employeeId}/score")
    public ApiResponse<EngagementScoreDto> getEmployeeScore(
            @PathVariable Long employeeId,
            @RequestParam String period) {
        return ApiResponse.success(engagementService.calculateEngagementScore(employeeId, period));
    }

    @GetMapping("/department/{departmentId}/dimension-ranking")
    public ApiResponse<DimensionRankingDto> getDimensionRanking(
            @PathVariable Long departmentId,
            @RequestParam String period) {
        return ApiResponse.success(engagementService.getDimensionRanking(departmentId, period));
    }

    @GetMapping("/at-risk")
    public ApiResponse<List<EngagementScoreDto>> getAtRiskEmployees(
            @RequestParam String period,
            @RequestParam(defaultValue = "6.0") double threshold) {
        return ApiResponse.success(engagementService.getAtRiskEmployees(period, threshold));
    }

    @GetMapping("/department/{departmentId}/trend")
    public ApiResponse<EngagementTrendDto> getEngagementTrend(
            @PathVariable Long departmentId,
            @RequestParam(defaultValue = "6") int periods) {
        return ApiResponse.success(engagementService.getEngagementTrend(departmentId, periods));
    }
}