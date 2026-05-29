package com.smarthr.recruitment.service;

import com.smarthr.common.exception.BusinessException;
import com.smarthr.recruitment.dto.*;
import com.smarthr.recruitment.model.RecruitmentChannel;
import com.smarthr.recruitment.model.RecruitmentCycle;
import com.smarthr.recruitment.model.RecruitmentFunnel;
import com.smarthr.recruitment.repository.RecruitmentChannelRepository;
import com.smarthr.recruitment.repository.RecruitmentCycleRepository;
import com.smarthr.recruitment.repository.RecruitmentFunnelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecruitmentFunnelServiceTest {

    @Mock
    private RecruitmentFunnelRepository funnelRepository;

    @Mock
    private RecruitmentChannelRepository channelRepository;

    @Mock
    private RecruitmentCycleRepository cycleRepository;

    private RecruitmentFunnelService service;

    @BeforeEach
    void setUp() {
        service = new RecruitmentFunnelService(funnelRepository, channelRepository, cycleRepository);
    }

    // ==================== Funnel Stage Tests ====================

    @Test
    void recordCandidateProgress_withValidRequest_returnsFunnelStage() {
        // Arrange
        FunnelRequest request = new FunnelRequest();
        request.setCandidateId(1L);
        request.setJobId(100L);
        request.setStage("applied");
        request.setSource("linkedin");
        request.setChannel("LinkedIn Premium");

        when(funnelRepository.insert(any(RecruitmentFunnel.class))).thenReturn(1);

        // Act
        FunnelStageDTO result = service.recordCandidateProgress(request);

        // Assert
        assertThat(result.getCandidateId()).isEqualTo(1L);
        assertThat(result.getJobId()).isEqualTo(100L);
        assertThat(result.getStage()).isEqualTo("applied");
        verify(funnelRepository).insert(any(RecruitmentFunnel.class));
    }

    @Test
    void updateCandidateStage_notFound_throwsException() {
        // Arrange
        Long id = 999L;
        when(funnelRepository.selectById(id)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> service.updateCandidateStage(id, "interview", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Funnel record not found");
    }

    // ==================== Conversion Rate Tests ====================

    @Test
    void calculateConversionRates_withNoData_returnsZeroRates() {
        // Arrange
        when(funnelRepository.selectList(null)).thenReturn(List.of());

        // Act
        ConversionRatesDTO result = service.calculateConversionRates(null, null);

        // Assert
        assertThat(result.getTotalCandidates()).isEqualTo(0);
        assertThat(result.getOverallConversionRate()).isEqualTo(0);
    }

    @Test
    void calculateConversionRates_withData_calculatesCorrectly() {
        // Arrange
        RecruitmentFunnel applied = createFunnel("applied");
        RecruitmentFunnel screening = createFunnel("screening");
        RecruitmentFunnel interview = createFunnel("interview");
        RecruitmentFunnel hired = createFunnel("hired");

        when(funnelRepository.selectList(null)).thenReturn(List.of(applied, screening, interview, hired));

        // Act
        ConversionRatesDTO result = service.calculateConversionRates(null, null);

        // Assert
        assertThat(result.getTotalCandidates()).isEqualTo(4);
        assertThat(result.getAppliedCount()).isEqualTo(1);
        assertThat(result.getHiredCount()).isEqualTo(1);
        assertThat(result.getHireRate()).isEqualTo(100.0); // 1 offer -> 1 hire
    }

    // ==================== Channel Effectiveness Tests ====================

    @Test
    void analyzeChannelEffectiveness_calculatesConversionRates() {
        // Arrange
        RecruitmentChannel channel = new RecruitmentChannel();
        channel.setId(1L);
        channel.setChannelName("LinkedIn");
        channel.setSource("linkedin");
        channel.setCandidatesGenerated(100);
        channel.setInterviewsConducted(50);
        channel.setOffersExtended(10);
        channel.setHiresMade(5);
        channel.setTotalSpent(5000.0);

        when(channelRepository.selectList(null)).thenReturn(List.of(channel));

        // Act
        List<ChannelEffectivenessDTO> results = service.analyzeChannelEffectiveness();

        // Assert
        assertThat(results).hasSize(1);
        ChannelEffectivenessDTO result = results.get(0);
        assertThat(result.getChannel()).isEqualTo("LinkedIn");
        assertThat(result.getInterviewRate()).isEqualTo(50.0); // 50/100
        assertThat(result.getHireRate()).isEqualTo(50.0); // 5/10
        assertThat(result.getCostPerCandidate()).isEqualTo(50.0); // 5000/100
        assertThat(result.getCostPerHire()).isEqualTo(1000.0); // 5000/5
    }

    @Test
    void updateChannelMetrics_notFound_throwsException() {
        // Arrange
        Long channelId = 999L;
        when(channelRepository.selectById(channelId)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> service.updateChannelMetrics(channelId, 100, 50, 10, 5))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Channel not found");
    }

    // ==================== Recruitment Cycle Tests ====================

    @Test
    void analyzeRecruitmentCycle_withNoData_returnsEmptyAnalysis() {
        // Arrange
        when(cycleRepository.selectList(null)).thenReturn(List.of());

        // Act
        CycleAnalysisDTO result = service.analyzeRecruitmentCycle(null);

        // Assert
        assertThat(result.getAverageCycleDays()).isEqualTo(0);
        assertThat(result.getTotalHires()).isEqualTo(0);
    }

    @Test
    void analyzeRecruitmentCycle_withData_calculatesAverages() {
        // Arrange
        RecruitmentCycle cycle1 = new RecruitmentCycle();
        cycle1.setJobId(1L);
        cycle1.setCycleDays(30);
        cycle1.setCostPerHire(5000.0);

        RecruitmentCycle cycle2 = new RecruitmentCycle();
        cycle2.setJobId(2L);
        cycle2.setCycleDays(45);
        cycle2.setCostPerHire(6000.0);

        when(cycleRepository.selectList(null)).thenReturn(List.of(cycle1, cycle2));

        // Act
        CycleAnalysisDTO result = service.analyzeRecruitmentCycle(null);

        // Assert
        assertThat(result.getTotalHires()).isEqualTo(2);
        assertThat(result.getAverageCycleDays()).isEqualTo(37.5); // (30+45)/2
        assertThat(result.getAverageCostPerHire()).isEqualTo(5500.0); // (5000+6000)/2
        assertThat(result.getFastestCycleDays()).isEqualTo(30);
        assertThat(result.getSlowestCycleDays()).isEqualTo(45);
    }

    // ==================== Helper Methods ====================

    private RecruitmentFunnel createFunnel(String stage) {
        RecruitmentFunnel funnel = new RecruitmentFunnel();
        funnel.setId(System.nanoTime());
        funnel.setCandidateId(1L);
        funnel.setJobId(100L);
        funnel.setStage(stage);
        funnel.setEnteredAt(LocalDateTime.now());
        funnel.setSource("linkedin");
        return funnel;
    }
}