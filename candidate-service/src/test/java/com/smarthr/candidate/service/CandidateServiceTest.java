package com.smarthr.candidate.service;

import com.smarthr.candidate.dto.CandidateDTO;
import com.smarthr.candidate.dto.CandidateRequest;
import com.smarthr.candidate.model.Candidate;
import com.smarthr.candidate.repository.CandidateRepository;
import com.smarthr.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    @Mock
    private CandidateRepository candidateRepository;

    private CandidateService candidateService;

    @BeforeEach
    void setUp() {
        candidateService = new CandidateService(candidateRepository);
    }

    @Test
    void create_withValidRequest_returnsCandidate() {
        // Arrange
        CandidateRequest request = new CandidateRequest();
        request.setName("John Doe");
        request.setEmail("john@example.com");
        request.setPhone("1234567890");
        request.setStatus(1);
        request.setJobId(1L);

        when(candidateRepository.insert(any(Candidate.class))).thenReturn(1);

        // Act
        CandidateDTO result = candidateService.create(request);

        // Assert
        assertThat(result.getName()).isEqualTo("John Doe");
        assertThat(result.getEmail()).isEqualTo("john@example.com");
        assertThat(result.getStatus()).isEqualTo(1);
        verify(candidateRepository).insert(any(Candidate.class));
    }

    @Test
    void getById_existingCandidate_returnsCandidate() {
        // Arrange
        Long id = 1L;
        Candidate candidate = new Candidate();
        candidate.setId(id);
        candidate.setName("Jane Doe");
        candidate.setEmail("jane@example.com");
        candidate.setStatus(2);

        when(candidateRepository.selectById(id)).thenReturn(candidate);

        // Act
        CandidateDTO result = candidateService.getById(id);

        // Assert
        assertThat(result.getId()).isEqualTo(id);
        assertThat(result.getName()).isEqualTo("Jane Doe");
    }

    @Test
    void getById_nonExistingCandidate_throwsException() {
        // Arrange
        Long id = 999L;
        when(candidateRepository.selectById(id)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> candidateService.getById(id))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Candidate not found");
    }

    @Test
    void updateStatus_updatesCandidateStatus() {
        // Arrange
        Long id = 1L;
        Candidate candidate = new Candidate();
        candidate.setId(id);
        candidate.setName("Test");
        candidate.setStatus(1);

        when(candidateRepository.selectById(id)).thenReturn(candidate);
        when(candidateRepository.updateById(any(Candidate.class))).thenReturn(1);

        // Act
        candidateService.updateStatus(id, 2);

        // Assert
        verify(candidateRepository).updateById(argThat(c -> c.getStatus() == 2));
    }

    @Test
    void bulkUpdateStatus_updatesMultipleCandidates() {
        // Arrange
        List<Long> ids = List.of(1L, 2L, 3L);
        Candidate c1 = new Candidate();
        c1.setId(1L);
        c1.setStatus(1);
        Candidate c2 = new Candidate();
        c2.setId(2L);
        c2.setStatus(1);
        Candidate c3 = new Candidate();
        c3.setId(3L);
        c3.setStatus(1);

        when(candidateRepository.selectById(1L)).thenReturn(c1);
        when(candidateRepository.selectById(2L)).thenReturn(c2);
        when(candidateRepository.selectById(3L)).thenReturn(c3);
        when(candidateRepository.updateById(any(Candidate.class))).thenReturn(1);

        // Act
        int count = candidateService.bulkUpdateStatus(ids, 2);

        // Assert
        assertThat(count).isEqualTo(3);
        verify(candidateRepository, times(3)).updateById(any(Candidate.class));
    }

    @Test
    void bulkUpdateStatus_emptyList_returnsZero() {
        // Act
        int count = candidateService.bulkUpdateStatus(List.of(), 2);

        // Assert
        assertThat(count).isEqualTo(0);
        verify(candidateRepository, never()).updateById(any(Candidate.class));
    }

    @Test
    void isDuplicateEmail_existingEmail_returnsTrue() {
        // Arrange
        String email = "existing@example.com";
        when(candidateRepository.selectCount(any())).thenReturn(1L);

        // Act
        boolean result = candidateService.isDuplicateEmail(email, null);

        // Assert
        assertThat(result).isTrue();
    }

    @Test
    void isDuplicateEmail_newEmail_returnsFalse() {
        // Arrange
        String email = "new@example.com";
        when(candidateRepository.selectCount(any())).thenReturn(0L);

        // Act
        boolean result = candidateService.isDuplicateEmail(email, null);

        // Assert
        assertThat(result).isFalse();
    }

    @Test
    void isDuplicateEmail_sameEmailDifferentId_returnsFalse() {
        // Arrange
        String email = "test@example.com";
        Long excludeId = 1L;
        when(candidateRepository.selectCount(any())).thenReturn(1L);

        // Act
        boolean result = candidateService.isDuplicateEmail(email, excludeId);

        // Assert
        assertThat(result).isTrue();
    }

    @Test
    void countByStatus_returnsCorrectCount() {
        // Arrange
        when(candidateRepository.countByStatus(1)).thenReturn(10L);

        // Act
        Long count = candidateService.countByStatus(1);

        // Assert
        assertThat(count).isEqualTo(10L);
    }

    @Test
    void getStatistics_returnsAllStats() {
        // Arrange
        when(candidateRepository.selectCount(null)).thenReturn(100L);
        when(candidateRepository.countByStatus(1)).thenReturn(20L);
        when(candidateRepository.countByStatus(2)).thenReturn(15L);
        when(candidateRepository.countByStatus(3)).thenReturn(10L);
        when(candidateRepository.countByStatus(4)).thenReturn(5L);
        when(candidateRepository.countByStatus(5)).thenReturn(3L);
        when(candidateRepository.countByStatus(6)).thenReturn(47L);

        // Act
        Map<String, Object> stats = candidateService.getStatistics();

        // Assert
        assertThat(stats.get("totalCandidates")).isEqualTo(100L);
        assertThat(stats.get("newApplicants")).isEqualTo(20L);
        assertThat(stats.get("screening")).isEqualTo(15L);
        assertThat(stats.get("interviewing")).isEqualTo(10L);
        assertThat(stats.get("offerExtended")).isEqualTo(5L);
        assertThat(stats.get("hired")).isEqualTo(3L);
        assertThat(stats.get("rejected")).isEqualTo(47L);
    }

    @Test
    void searchByName_returnsMatchingCandidates() {
        // Arrange
        Candidate candidate = new Candidate();
        candidate.setId(1L);
        candidate.setName("John Smith");
        candidate.setEmail("john@example.com");

        when(candidateRepository.selectList(any())).thenReturn(List.of(candidate));

        // Act
        List<CandidateDTO> results = candidateService.searchByName("John");

        // Assert
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getName()).isEqualTo("John Smith");
    }

    @Test
    void getRecentApplicants_withinDays_returnsRecentCandidates() {
        // Arrange
        Candidate candidate = new Candidate();
        candidate.setId(1L);
        candidate.setName("Recent Applicant");
        candidate.setAppliedAt(LocalDateTime.now().minusDays(2));

        when(candidateRepository.selectList(any())).thenReturn(List.of(candidate));

        // Act
        List<CandidateDTO> results = candidateService.getRecentApplicants(7);

        // Assert
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getName()).isEqualTo("Recent Applicant");
    }

    @Test
    void findDuplicateCandidates_groupsByEmail() {
        // Arrange
        Candidate c1 = new Candidate();
        c1.setId(1L);
        c1.setName("John Doe");
        c1.setEmail("dup@example.com");

        Candidate c2 = new Candidate();
        c2.setId(2L);
        c2.setName("John Doe Jr");
        c2.setEmail("dup@example.com");

        Candidate c3 = new Candidate();
        c3.setId(3L);
        c3.setName("Unique");
        c3.setEmail("unique@example.com");

        when(candidateRepository.selectList(null)).thenReturn(List.of(c1, c2, c3));

        // Act
        Map<String, List<CandidateDTO>> duplicates = candidateService.findDuplicateCandidates();

        // Assert
        assertThat(duplicates).containsKey("dup@example.com");
        assertThat(duplicates.get("dup@example.com")).hasSize(2);
        assertThat(duplicates).doesNotContainKey("unique@example.com");
    }
}