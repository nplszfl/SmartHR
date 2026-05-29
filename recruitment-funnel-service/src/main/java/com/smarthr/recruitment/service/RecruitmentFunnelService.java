package com.smarthr.recruitment.service;

import com.smarthr.common.dto.PageResponse;
import com.smarthr.common.exception.BusinessException;
import com.smarthr.recruitment.dto.*;
import com.smarthr.recruitment.model.RecruitmentChannel;
import com.smarthr.recruitment.model.RecruitmentCycle;
import com.smarthr.recruitment.model.RecruitmentFunnel;
import com.smarthr.recruitment.repository.RecruitmentChannelRepository;
import com.smarthr.recruitment.repository.RecruitmentCycleRepository;
import com.smarthr.recruitment.repository.RecruitmentFunnelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecruitmentFunnelService {

    private final RecruitmentFunnelRepository funnelRepository;
    private final RecruitmentChannelRepository channelRepository;
    private final RecruitmentCycleRepository cycleRepository;

    // ==================== Funnel Stage Tracking ====================

    @Transactional
    public FunnelStageDTO recordCandidateProgress(FunnelRequest request) {
        RecruitmentFunnel funnel = new RecruitmentFunnel();
        funnel.setCandidateId(request.getCandidateId());
        funnel.setJobId(request.getJobId());
        funnel.setStage(request.getStage());
        funnel.setStageOrder(getStageOrder(request.getStage()));
        funnel.setEnteredAt(LocalDateTime.now());
        funnel.setSource(request.getSource());
        funnel.setChannel(request.getChannel());
        
        funnelRepository.insert(funnel);
        log.info("Recorded candidate {} progress to stage {} for job {}", 
                request.getCandidateId(), request.getStage(), request.getJobId());
        
        return toFunnelStageDTO(funnel);
    }

    @Transactional
    public FunnelStageDTO updateCandidateStage(Long id, String newStage, String exitReason) {
        RecruitmentFunnel funnel = funnelRepository.selectById(id);
        if (funnel == null) {
            throw new BusinessException(404, "Funnel record not found");
        }
        
        funnel.setExitedAt(LocalDateTime.now());
        funnel.setExitReason(exitReason);
        funnelRepository.updateById(funnel);
        
        // Create new stage record
        RecruitmentFunnel newFunnel = new RecruitmentFunnel();
        newFunnel.setCandidateId(funnel.getCandidateId());
        newFunnel.setJobId(funnel.getJobId());
        newFunnel.setStage(newStage);
        newFunnel.setStageOrder(getStageOrder(newStage));
        newFunnel.setEnteredAt(LocalDateTime.now());
        newFunnel.setSource(funnel.getSource());
        newFunnel.setChannel(funnel.getChannel());
        
        funnelRepository.insert(newFunnel);
        log.info("Updated candidate {} to new stage {}", funnel.getCandidateId(), newStage);
        
        return toFunnelStageDTO(newFunnel);
    }

    // ==================== Conversion Rate Analysis ====================

    public ConversionRatesDTO calculateConversionRates(Long jobId, String source) {
        List<RecruitmentFunnel> records;
        if (jobId != null) {
            records = funnelRepository.findByJobId(jobId);
        } else if (source != null) {
            records = funnelRepository.findBySource(source);
        } else {
            records = funnelRepository.selectList(null);
        }
        
        // Calculate counts for each stage
        Map<String, Long> stageCounts = records.stream()
                .collect(Collectors.groupingBy(RecruitmentFunnel::getStage, Collectors.counting()));
        
        long applied = stageCounts.getOrDefault("applied", 0L);
        long screening = stageCounts.getOrDefault("screening", 0L);
        long interview = stageCounts.getOrDefault("interview", 0L);
        long offer = stageCounts.getOrDefault("offer", 0L);
        long hired = stageCounts.getOrDefault("hired", 0L);
        
        ConversionRatesDTO dto = new ConversionRatesDTO();
        dto.setTotalCandidates(applied);
        dto.setAppliedCount(applied);
        dto.setScreeningCount(screening);
        dto.setInterviewCount(interview);
        dto.setOfferCount(offer);
        dto.setHiredCount(hired);
        dto.setRejectedCount(stageCounts.getOrDefault("rejected", 0L));
        
        // Calculate conversion rates
        dto.setScreeningRate(applied > 0 ? (double) screening / applied * 100 : 0);
        dto.setInterviewRate(screening > 0 ? (double) interview / screening * 100 : 0);
        dto.setOfferRate(interview > 0 ? (double) offer / interview * 100 : 0);
        dto.setHireRate(offer > 0 ? (double) hired / offer * 100 : 0);
        dto.setOverallConversionRate(applied > 0 ? (double) hired / applied * 100 : 0);
        
        return dto;
    }

    public FunnelAnalyticsDTO getFunnelAnalytics(Long jobId, LocalDate startDate, LocalDate endDate) {
        List<RecruitmentFunnel> records;
        if (jobId != null) {
            records = funnelRepository.findByJobId(jobId);
        } else {
            records = funnelRepository.selectList(null);
        }
        
        // Filter by date range
        records = records.stream()
                .filter(r -> r.getEnteredAt() != null)
                .filter(r -> {
                    LocalDate enteredDate = r.getEnteredAt().toLocalDate();
                    return !enteredDate.isBefore(startDate) && !enteredDate.isAfter(endDate);
                })
                .collect(Collectors.toList());
        
        FunnelAnalyticsDTO analytics = new FunnelAnalyticsDTO();
        analytics.setTotalCandidates((long) records.size());
        
        // Stage distribution
        Map<String, Long> stageDistribution = records.stream()
                .collect(Collectors.groupingBy(RecruitmentFunnel::getStage, Collectors.counting()));
        analytics.setStageDistribution(stageDistribution);
        
        // Source distribution
        Map<String, Long> sourceDistribution = records.stream()
                .collect(Collectors.groupingBy(r -> r.getSource() != null ? r.getSource() : "unknown", Collectors.counting()));
        analytics.setSourceDistribution(sourceDistribution);
        
        // Calculate averages
        calculateAverages(records, analytics);
        
        return analytics;
    }

    private void calculateAverages(List<RecruitmentFunnel> records, FunnelAnalyticsDTO analytics) {
        // Calculate stage durations
        Map<String, List<Long>> stageDurations = new HashMap<>();
        for (RecruitmentFunnel record : records) {
            if (record.getEnteredAt() != null && record.getExitedAt() != null) {
                long hours = ChronoUnit.HOURS.between(record.getEnteredAt(), record.getExitedAt());
                stageDurations.computeIfAbsent(record.getStage(), k -> new ArrayList<>()).add(hours);
            }
        }
        
        Map<String, Double> avgDurations = new HashMap<>();
        for (Map.Entry<String, List<Long>> entry : stageDurations.entrySet()) {
            double avg = entry.getValue().stream().mapToLong(v -> v).average().orElse(0);
            avgDurations.put(entry.getKey(), avg);
        }
        analytics.setAverageStageDuration(avgDurations);
    }

    // ==================== Recruitment Cycle Analysis ====================

    public CycleAnalysisDTO analyzeRecruitmentCycle(Long jobId) {
        List<RecruitmentCycle> cycles;
        if (jobId != null) {
            cycles = cycleRepository.findByJobId(jobId);
        } else {
            cycles = cycleRepository.selectList(null);
        }
        
        CycleAnalysisDTO dto = new CycleAnalysisDTO();
        
        if (cycles.isEmpty()) {
            dto.setAverageCycleDays(0.0);
            dto.setAverageCostPerHire(0.0);
            dto.setTotalHires(0);
            return dto;
        }
        
        // Calculate averages
        double avgCycleDays = cycles.stream()
                .filter(c -> c.getCycleDays() != null)
                .mapToInt(RecruitmentCycle::getCycleDays)
                .average()
                .orElse(0);
        
        double avgCost = cycles.stream()
                .filter(c -> c.getCostPerHire() != null)
                .mapToDouble(RecruitmentCycle::getCostPerHire)
                .average()
                .orElse(0);
        
        dto.setAverageCycleDays(avgCycleDays);
        dto.setAverageCostPerHire(avgCost);
        dto.setTotalHires(cycles.size());
        dto.setFastestCycleDays(cycles.stream()
                .filter(c -> c.getCycleDays() != null)
                .mapToInt(RecruitmentCycle::getCycleDays)
                .min()
                .orElse(0));
        dto.setSlowestCycleDays(cycles.stream()
                .filter(c -> c.getCycleDays() != null)
                .mapToInt(RecruitmentCycle::getCycleDays)
                .max()
                .orElse(0));
        
        // Stage breakdown
        Map<String, Double> stageBreakdown = new HashMap<>();
        stageBreakdown.put("sourcing", 2.0);
        stageBreakdown.put("screening", avgCycleDays * 0.2);
        stageBreakdown.put("interview", avgCycleDays * 0.4);
        stageBreakdown.put("offer", avgCycleDays * 0.15);
        stageBreakdown.put("onboarding", avgCycleDays * 0.25);
        dto.setStageBreakdown(stageBreakdown);
        
        return dto;
    }

    // ==================== Channel Effectiveness Analysis ====================

    public List<ChannelEffectivenessDTO> analyzeChannelEffectiveness() {
        List<RecruitmentChannel> channels = channelRepository.selectList(null);
        
        return channels.stream().map(channel -> {
            ChannelEffectivenessDTO dto = new ChannelEffectivenessDTO();
            dto.setChannel(channel.getChannelName());
            dto.setSource(channel.getSource());
            dto.setCandidatesGenerated(channel.getCandidatesGenerated());
            dto.setInterviewsConducted(channel.getInterviewsConducted());
            dto.setOffersExtended(channel.getOffersExtended());
            dto.setHiresMade(channel.getHiresMade());
            
            // Calculate conversion rates
            long candidates = channel.getCandidatesGenerated();
            long interviews = channel.getInterviewsConducted();
            long offers = channel.getOffersExtended();
            long hires = channel.getHiresMade();
            
            dto.setInterviewRate(candidates > 0 ? (double) interviews / candidates * 100 : 0);
            dto.setOfferRate(interviews > 0 ? (double) offers / interviews * 100 : 0);
            dto.setHireRate(offers > 0 ? (double) hires / offers * 100 : 0);
            dto.setOverallConversionRate(candidates > 0 ? (double) hires / candidates * 100 : 0);
            
            // Calculate cost effectiveness
            double costPerCandidate = candidates > 0 ? channel.getTotalSpent() / candidates : 0;
            double costPerHire = hires > 0 ? channel.getTotalSpent() / hires : 0;
            dto.setCostPerCandidate(costPerCandidate);
            dto.setCostPerHire(costPerHire);
            
            return dto;
        }).sorted((a, b) -> Double.compare(b.getOverallConversionRate(), a.getOverallConversionRate()))
          .collect(Collectors.toList());
    }

    @Transactional
    public void updateChannelMetrics(Long channelId, int candidates, int interviews, int offers, int hires) {
        RecruitmentChannel channel = channelRepository.selectById(channelId);
        if (channel == null) {
            throw new BusinessException(404, "Channel not found");
        }
        
        channel.setCandidatesGenerated(candidates);
        channel.setInterviewsConducted(interviews);
        channel.setOffersExtended(offers);
        channel.setHiresMade(hires);
        channelRepository.updateById(channel);
        
        log.info("Updated channel {} metrics", channel.getChannelName());
    }

    // ==================== DTO Converters ====================

    private FunnelStageDTO toFunnelStageDTO(RecruitmentFunnel funnel) {
        FunnelStageDTO dto = new FunnelStageDTO();
        dto.setId(funnel.getId());
        dto.setCandidateId(funnel.getCandidateId());
        dto.setJobId(funnel.getJobId());
        dto.setStage(funnel.getStage());
        dto.setStageOrder(funnel.getStageOrder());
        dto.setEnteredAt(funnel.getEnteredAt());
        dto.setExitedAt(funnel.getExitedAt());
        dto.setExitReason(funnel.getExitReason());
        dto.setSource(funnel.getSource());
        dto.setChannel(funnel.getChannel());
        return dto;
    }

    private int getStageOrder(String stage) {
        return switch (stage) {
            case "applied" -> 1;
            case "screening" -> 2;
            case "interview" -> 3;
            case "offer" -> 4;
            case "hired" -> 5;
            case "rejected" -> 0;
            default -> 0;
        };
    }
}