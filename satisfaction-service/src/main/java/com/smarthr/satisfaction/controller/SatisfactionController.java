package com.smarthr.satisfaction.controller;

import com.smarthr.satisfaction.dto.*;
import com.smarthr.satisfaction.service.SatisfactionService;
import com.smarthr.common.dto.ApiResponse;
import com.smarthr.common.dto.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/satisfaction")
@RequiredArgsConstructor
public class SatisfactionController {
    private final SatisfactionService satisfactionService;

    // ==================== Survey Management ====================

    @PostMapping("/surveys")
    public ApiResponse<SurveyDTO> submitSurvey(@Valid @RequestBody SurveyRequest request) {
        return ApiResponse.success(satisfactionService.submitSurvey(request));
    }

    @GetMapping("/surveys/{id}")
    public ApiResponse<SurveyDTO> getSurvey(@PathVariable Long id) {
        return ApiResponse.success(satisfactionService.getSurveyById(id));
    }

    @GetMapping("/surveys/employee/{employeeId}")
    public ApiResponse<List<SurveyDTO>> getSurveysByEmployee(@PathVariable Long employeeId) {
        return ApiResponse.success(satisfactionService.getSurveysByEmployee(employeeId));
    }

    @GetMapping("/surveys/category/{category}")
    public ApiResponse<PageResponse<SurveyDTO>> getSurveysByCategory(
            @PathVariable String category,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(satisfactionService.getSurveysByCategory(category, page, size));
    }

    @GetMapping("/surveys/recent")
    public ApiResponse<List<SurveyDTO>> getRecentSurveys(@RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.success(satisfactionService.getRecentSurveys(limit));
    }

    // ==================== Trend Analysis ====================

    @GetMapping("/trends")
    public ApiResponse<SatisfactionTrendDTO> getTrend(
            @RequestParam(defaultValue = "quarterly") String category,
            @RequestParam(defaultValue = "6") int months) {
        return ApiResponse.success(satisfactionService.getSatisfactionTrend(category, months));
    }

    @GetMapping("/statistics")
    public ApiResponse<Map<String, Object>> getStatistics(
            @RequestParam(defaultValue = "quarterly") String category,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(satisfactionService.getSurveyStatistics(category, startDate, endDate));
    }

    // ==================== Turnover Risk ====================

    @PostMapping("/risk/assess/{employeeId}")
    public ApiResponse<TurnoverRiskDTO> assessRisk(@PathVariable Long employeeId) {
        return ApiResponse.success(satisfactionService.assessTurnoverRisk(employeeId));
    }

    @GetMapping("/risk/analysis")
    public ApiResponse<RiskAnalysisDTO> getRiskAnalysis() {
        return ApiResponse.success(satisfactionService.getRiskAnalysis());
    }

    @GetMapping("/risk/level/{riskLevel}")
    public ApiResponse<List<TurnoverRiskDTO>> getByRiskLevel(@PathVariable String riskLevel) {
        return ApiResponse.success(satisfactionService.getEmployeesByRiskLevel(riskLevel));
    }

    @GetMapping("/risk/critical")
    public ApiResponse<List<TurnoverRiskDTO>> getCriticalRisks() {
        return ApiResponse.success(satisfactionService.getCriticalRisks());
    }

    @PatchMapping("/risk/{id}")
    public ApiResponse<TurnoverRiskDTO> updateRiskReview(
            @PathVariable Long id,
            @RequestParam String recommendation,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate nextReviewDate) {
        return ApiResponse.success(satisfactionService.updateRiskReview(id, recommendation, nextReviewDate));
    }
}