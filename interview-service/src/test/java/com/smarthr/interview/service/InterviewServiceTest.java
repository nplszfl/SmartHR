package com.smarthr.interview.service;

import com.smarthr.common.exception.BusinessException;
import com.smarthr.interview.dto.InterviewDTO;
import com.smarthr.interview.dto.InterviewRequest;
import com.smarthr.interview.model.Interview;
import com.smarthr.interview.repository.InterviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock
    private InterviewRepository interviewRepository;

    private InterviewService interviewService;

    @BeforeEach
    void setUp() {
        interviewService = new InterviewService(interviewRepository);
    }

    @Test
    void create_withValidRequest_returnsInterview() {
        // Arrange
        InterviewRequest request = new InterviewRequest();
        request.setCandidateId(1L);
        request.setJobId(1L);
        request.setInterviewerId(1L);
        request.setScheduledAt(LocalDateTime.now().plusDays(1));
        request.setDuration(60);
        request.setType(1);

        when(interviewRepository.insert(any(Interview.class))).thenReturn(1);

        // Act
        InterviewDTO result = interviewService.create(request);

        // Assert
        assertThat(result.getCandidateId()).isEqualTo(1L);
        assertThat(result.getJobId()).isEqualTo(1L);
        assertThat(result.getStatus()).isEqualTo(1);
        verify(interviewRepository).insert(any(Interview.class));
    }

    @Test
    void getById_existingInterview_returnsInterview() {
        // Arrange
        Long id = 1L;
        Interview interview = new Interview();
        interview.setId(id);
        interview.setCandidateId(1L);
        interview.setStatus(1);

        when(interviewRepository.selectById(id)).thenReturn(interview);

        // Act
        InterviewDTO result = interviewService.getById(id);

        // Assert
        assertThat(result.getId()).isEqualTo(id);
    }

    @Test
    void getById_nonExistingInterview_throwsException() {
        // Arrange
        Long id = 999L;
        when(interviewRepository.selectById(id)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> interviewService.getById(id))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Interview not found");
    }

    @Test
    void startInterview_setsStatusToInProgress() {
        // Arrange
        Long id = 1L;
        Interview interview = new Interview();
        interview.setId(id);
        interview.setStatus(1);

        when(interviewRepository.selectById(id)).thenReturn(interview);
        when(interviewRepository.updateById(any(Interview.class))).thenReturn(1);

        // Act
        InterviewDTO result = interviewService.startInterview(id);

        // Assert
        assertThat(result.getStatus()).isEqualTo(2);
        assertThat(result.getStartedAt()).isNotNull();
    }

    @Test
    void completeInterview_setsCompletionDetails() {
        // Arrange
        Long id = 1L;
        Interview interview = new Interview();
        interview.setId(id);
        interview.setStatus(2);

        when(interviewRepository.selectById(id)).thenReturn(interview);
        when(interviewRepository.updateById(any(Interview.class))).thenReturn(1);

        // Act
        InterviewDTO result = interviewService.completeInterview(id, 4, "Good candidate", "hire");

        // Assert
        assertThat(result.getStatus()).isEqualTo(3);
        assertThat(result.getRating()).isEqualTo(4);
        assertThat(result.getFeedback()).isEqualTo("Good candidate");
        assertThat(result.getResultRecommendation()).isEqualTo("hire");
        assertThat(result.getEndedAt()).isNotNull();
    }

    @Test
    void cancelInterview_setsStatusToCancelled() {
        // Arrange
        Long id = 1L;
        Interview interview = new Interview();
        interview.setId(id);
        interview.setStatus(1);

        when(interviewRepository.selectById(id)).thenReturn(interview);
        when(interviewRepository.updateById(any(Interview.class))).thenReturn(1);

        // Act
        InterviewDTO result = interviewService.cancelInterview(id);

        // Assert
        assertThat(result.getStatus()).isEqualTo(4);
    }

    @Test
    void rescheduleInterview_updatesScheduledTime() {
        // Arrange
        Long id = 1L;
        Interview interview = new Interview();
        interview.setId(id);
        interview.setStatus(1);
        interview.setScheduledAt(LocalDateTime.now());

        LocalDateTime newTime = LocalDateTime.now().plusDays(2);
        when(interviewRepository.selectById(id)).thenReturn(interview);
        when(interviewRepository.updateById(any(Interview.class))).thenReturn(1);

        // Act
        InterviewDTO result = interviewService.rescheduleInterview(id, newTime);

        // Assert
        assertThat(result.getStatus()).isEqualTo(5);
        assertThat(result.getScheduledAt()).isEqualTo(newTime);
    }

    @Test
    void bulkUpdateStatus_updatesMultipleInterviews() {
        // Arrange
        List<Long> ids = List.of(1L, 2L, 3L);
        Interview i1 = new Interview();
        i1.setId(1L);
        i1.setStatus(1);
        Interview i2 = new Interview();
        i2.setId(2L);
        i2.setStatus(1);
        Interview i3 = new Interview();
        i3.setId(3L);
        i3.setStatus(1);

        when(interviewRepository.selectById(1L)).thenReturn(i1);
        when(interviewRepository.selectById(2L)).thenReturn(i2);
        when(interviewRepository.selectById(3L)).thenReturn(i3);
        when(interviewRepository.updateById(any(Interview.class))).thenReturn(1);

        // Act
        int count = interviewService.bulkUpdateStatus(ids, 4);

        // Assert
        assertThat(count).isEqualTo(3);
        verify(interviewRepository, times(3)).updateById(any(Interview.class));
    }

    @Test
    void bulkUpdateStatus_emptyList_returnsZero() {
        // Act
        int count = interviewService.bulkUpdateStatus(List.of(), 4);

        // Assert
        assertThat(count).isEqualTo(0);
        verify(interviewRepository, never()).updateById(any(Interview.class));
    }

    @Test
    void getByDateRange_returnsInterviewsInRange() {
        // Arrange
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = LocalDate.now().plusDays(7);
        Interview interview = new Interview();
        interview.setId(1L);
        interview.setScheduledAt(startDate.plusDays(2).atStartOfDay());

        when(interviewRepository.selectList(any())).thenReturn(List.of(interview));

        // Act
        List<InterviewDTO> results = interviewService.getByDateRange(startDate, endDate);

        // Assert
        assertThat(results).hasSize(1);
    }

    @Test
    void getAverageRating_calculatesCorrectly() {
        // Arrange
        Long interviewerId = 1L;
        Interview i1 = new Interview();
        i1.setInterviewerId(interviewerId);
        i1.setRating(5);
        Interview i2 = new Interview();
        i2.setInterviewerId(interviewerId);
        i2.setRating(3);
        Interview i3 = new Interview();
        i3.setInterviewerId(interviewerId);
        i3.setRating(4);

        when(interviewRepository.selectList(any())).thenReturn(List.of(i1, i2, i3));

        // Act
        Double avg = interviewService.getAverageRating(interviewerId);

        // Assert
        assertThat(avg).isEqualTo(4.0);
    }

    @Test
    void getAverageRating_noRatings_returnsNull() {
        // Arrange
        Long interviewerId = 1L;
        Interview i1 = new Interview();
        i1.setInterviewerId(interviewerId);

        when(interviewRepository.selectList(any())).thenReturn(List.of(i1));

        // Act
        Double avg = interviewService.getAverageRating(interviewerId);

        // Assert
        assertThat(avg).isNull();
    }

    @Test
    void countByType_groupsCorrectly() {
        // Arrange
        Interview i1 = new Interview();
        i1.setType(1);
        Interview i2 = new Interview();
        i2.setType(1);
        Interview i3 = new Interview();
        i3.setType(2);

        when(interviewRepository.selectList(null)).thenReturn(List.of(i1, i2, i3));

        // Act
        Map<Integer, Long> counts = interviewService.countByType();

        // Assert
        assertThat(counts.get(1)).isEqualTo(2L);
        assertThat(counts.get(2)).isEqualTo(1L);
    }

    @Test
    void getCandidateHiringSummary_returnsCompleteSummary() {
        // Arrange
        Long candidateId = 1L;
        Interview i1 = new Interview();
        i1.setStatus(3);
        i1.setRating(5);
        i1.setResultRecommendation("strong_hire");
        Interview i2 = new Interview();
        i2.setStatus(3);
        i2.setRating(3);
        i2.setResultRecommendation("hire");
        Interview i3 = new Interview();
        i3.setStatus(1);

        when(interviewRepository.findByCandidateId(candidateId)).thenReturn(List.of(i1, i2, i3));

        // Act
        Map<String, Object> summary = interviewService.getCandidateHiringSummary(candidateId);

        // Assert
        assertThat(summary.get("totalInterviews")).isEqualTo(3L);
        assertThat(summary.get("completedInterviews")).isEqualTo(2L);
        assertThat(summary.get("strongHires")).isEqualTo(1L);
        assertThat(summary.get("noHires")).isEqualTo(0L);
    }

    @Test
    void getStatistics_returnsAllStats() {
        // Arrange
        when(interviewRepository.selectCount(null)).thenReturn(50L);
        when(interviewRepository.countByStatus(1)).thenReturn(10L);
        when(interviewRepository.countByStatus(2)).thenReturn(5L);
        when(interviewRepository.countByStatus(3)).thenReturn(30L);
        when(interviewRepository.countByStatus(4)).thenReturn(3L);
        when(interviewRepository.countByStatus(5)).thenReturn(2L);

        // Act
        Map<String, Object> stats = interviewService.getStatistics();

        // Assert
        assertThat(stats.get("totalInterviews")).isEqualTo(50L);
        assertThat(stats.get("scheduled")).isEqualTo(10L);
        assertThat(stats.get("completed")).isEqualTo(30L);
    }

    @Test
    void countByStatus_returnsCorrectCount() {
        // Arrange
        when(interviewRepository.countByStatus(3)).thenReturn(25L);

        // Act
        Long count = interviewService.countByStatus(3);

        // Assert
        assertThat(count).isEqualTo(25L);
    }
}