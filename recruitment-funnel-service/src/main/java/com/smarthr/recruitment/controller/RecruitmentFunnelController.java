package com.smarthr.recruitment.controller;

import com.smarthr.common.dto.ApiResponse;
import com.smarthr.recruitment.dto.*;
import com.smarthr.recruitment.service.RecruitmentFunnelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/recruitment/funnel")
@RequiredArgsConstructor
public class RecruitmentFunnelController {
    private final RecruitmentFunnelService funnelService;

    // ==================== Funnel Stage Tracking ====================

    @PostMapping("/stage")
    public ApiResponse<FunnelStageDTO> recordProgress(@Valid @RequestBody FunnelRequest request) {
        return ApiResponse.success(funnelService.recordCandidateProgress(request));
    }

    @PutMapping("/stage/{id}")
    public ApiResponse<FunnelStageDTO> updateStage(@PathVariable Long id,
                                                  @RequestParam String newStage,
                                                  @RequestParam(required = false) String exitReason) {
        return ApiResponse.success(funnelService.updateCandidateStage(id, newStage, exitReason));
    }

    @GetMapping("/stage/{candidateId}")
    public ApiResponse<List<FunnelStageDTO>> getCandidateProgress(@PathVariable Long candidateId) {
        // This would be implemented to return all stages for a candidate
        return ApiResponse.success(List.of());
    }

    // ==================== Conversion Rate Analysis ====================

    @GetMapping("/conversion")
    public ApiResponse<ConversionRatesDTO> getConversionRates(
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) String source) {
        return ApiResponse.success(funnelService.calculateConversionRates(jobId, source));
    }

    @GetMapping("/analytics")
    public ApiResponse<FunnelAnalyticsDTO> getFunnelAnalytics(
            @RequestParam(required = false) Long jobId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(funnelService.getFunnelAnalytics(jobId, startDate, endDate));
    }

    @GetMapping("/stages")
    public ApiResponse<Map<String, Long>> getStageDistribution(
            @RequestParam(required = false) Long jobId) {
        ConversionRatesDTO rates = funnelService.calculateConversionRates(jobId, null);
        return ApiResponse.success(Map.of(
                "applied", rates.getAppliedCount(),
                "screening", rates.getScreeningCount(),
                "interview", rates.getInterviewCount(),
                "offer", rates.getOfferCount(),
                "hired", rates.getHiredCount()
        ));
    }

    // ==================== Recruitment Cycle Analysis ====================

    @GetMapping("/cycle")
    public ApiResponse<CycleAnalysisDTO> getCycleAnalysis(@RequestParam(required = false) Long jobId) {
        return ApiResponse.success(funnelService.analyzeRecruitmentCycle(jobId));
    }

    // ==================== Channel Effectiveness ====================

    @GetMapping("/channels")
    public ApiResponse<List<ChannelEffectivenessDTO>> getChannelEffectiveness() {
        return ApiResponse.success(funnelService.analyzeChannelEffectiveness());
    }

    @PutMapping("/channels/{id}/metrics")
    public ApiResponse<Void> updateChannelMetrics(@PathVariable Long id,
                                                 @RequestParam int candidates,
                                                 @RequestParam int interviews,
                                                 @RequestParam int offers,
                                                 @RequestParam int hires) {
        funnelService.updateChannelMetrics(id, candidates, interviews, offers, hires);
        return ApiResponse.success("Channel metrics updated successfully", null);
    }
}