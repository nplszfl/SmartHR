package com.smarthr.job.service;

import com.smarthr.common.exception.BusinessException;
import com.smarthr.job.dto.JobRequest;
import com.smarthr.job.dto.JobDTO;
import com.smarthr.job.model.Job;
import com.smarthr.job.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for JobService.
 * Tests job CRUD operations and business logic validations.
 */
@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    private JobService jobService;

    @BeforeEach
    void setUp() {
        jobService = new JobService(jobRepository);
    }

    @Test
    void create_withValidRequest_createsJob() {
        // Arrange
        JobRequest request = new JobRequest();
        request.setTitle("Software Engineer");
        request.setDepartment("Engineering");
        request.setLocation("New York");
        request.setSalaryMin(new BigDecimal("80000"));
        request.setSalaryMax(new BigDecimal("120000"));
        request.setStatus(1);

        when(jobRepository.insert(any(Job.class))).thenReturn(1);

        // Act
        JobDTO result = jobService.create(request);

        // Assert
        assertThat(result.getTitle()).isEqualTo("Software Engineer");
        assertThat(result.getApplicationCount()).isEqualTo(0);
        verify(jobRepository).insert(any(Job.class));
    }

    @Test
    void create_withInvalidSalaryRange_throwsBusinessException() {
        // Arrange
        JobRequest request = new JobRequest();
        request.setTitle("Software Engineer");
        request.setDepartment("Engineering");
        request.setSalaryMin(new BigDecimal("120000"));
        request.setSalaryMax(new BigDecimal("80000")); // Max less than min

        // Act & Assert
        assertThatThrownBy(() -> jobService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Maximum salary must be greater than minimum salary");
    }

    @Test
    void create_withInvalidStatus_throwsBusinessException() {
        // Arrange
        JobRequest request = new JobRequest();
        request.setTitle("Software Engineer");
        request.setDepartment("Engineering");
        request.setStatus(5); // Invalid status

        // Act & Assert
        assertThatThrownBy(() -> jobService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid status");
    }

    @Test
    void getById_whenExists_returnsJob() {
        // Arrange
        Long jobId = 1L;
        Job job = new Job();
        job.setId(jobId);
        job.setTitle("Software Engineer");
        job.setStatus(2);

        when(jobRepository.selectById(jobId)).thenReturn(job);

        // Act
        JobDTO result = jobService.getById(jobId);

        // Assert
        assertThat(result.getTitle()).isEqualTo("Software Engineer");
    }

    @Test
    void getById_whenNotExists_throwsBusinessException() {
        // Arrange
        Long jobId = 999L;
        when(jobRepository.selectById(jobId)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> jobService.getById(jobId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Job not found");
    }

    @Test
    void update_updatesFields() {
        // Arrange
        Long jobId = 1L;
        Job existing = new Job();
        existing.setId(jobId);
        existing.setTitle("Software Engineer");
        existing.setDepartment("Engineering");

        JobRequest request = new JobRequest();
        request.setTitle("Senior Software Engineer");
        request.setDepartment("Engineering");
        request.setLocation("San Francisco");
        request.setSalaryMin(new BigDecimal("100000"));
        request.setSalaryMax(new BigDecimal("150000"));

        when(jobRepository.selectById(jobId)).thenReturn(existing);
        when(jobRepository.updateById(any(Job.class))).thenReturn(1);

        // Act
        JobDTO result = jobService.update(jobId, request);

        // Assert
        assertThat(result.getTitle()).isEqualTo("Senior Software Engineer");
    }

    @Test
    void updateStatus_toPublished_setsPublishedAt() {
        // Arrange
        Long jobId = 1L;
        Job job = new Job();
        job.setId(jobId);
        job.setStatus(1);

        when(jobRepository.selectById(jobId)).thenReturn(job);
        when(jobRepository.updateById(any(Job.class))).thenReturn(1);

        // Act
        jobService.updateStatus(jobId, 2);

        // Assert
        verify(jobRepository).updateById(argThat(j -> j.getPublishedAt() != null));
    }

    @Test
    void updateStatus_toClosed_setsClosedAt() {
        // Arrange
        Long jobId = 1L;
        Job job = new Job();
        job.setId(jobId);
        job.setStatus(2);

        when(jobRepository.selectById(jobId)).thenReturn(job);
        when(jobRepository.updateById(any(Job.class))).thenReturn(1);

        // Act
        jobService.updateStatus(jobId, 4);

        // Assert
        verify(jobRepository).updateById(argThat(j -> j.getClosedAt() != null));
    }

    @Test
    void incrementApplicationCount_incrementsCount() {
        // Arrange
        Long jobId = 1L;
        Job job = new Job();
        job.setId(jobId);
        job.setApplicationCount(5);

        when(jobRepository.selectById(jobId)).thenReturn(job);
        when(jobRepository.updateById(any(Job.class))).thenReturn(1);

        // Act
        jobService.incrementApplicationCount(jobId);

        // Assert
        verify(jobRepository).updateById(argThat(j -> j.getApplicationCount() == 6));
    }

    @Test
    void getByStatus_returnsCorrectJobs() {
        // Arrange
        Job job = new Job();
        job.setId(1L);
        job.setStatus(2);

        when(jobRepository.findByStatus(2)).thenReturn(List.of(job));

        // Act
        List<JobDTO> result = jobService.getByStatus(2);

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(2);
    }

    @Test
    void getByDepartment_returnsDepartmentJobs() {
        // Arrange
        Job job = new Job();
        job.setId(1L);
        job.setDepartment("Engineering");

        when(jobRepository.findByDepartment("Engineering")).thenReturn(List.of(job));

        // Act
        List<JobDTO> result = jobService.getByDepartment("Engineering");

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDepartment()).isEqualTo("Engineering");
    }

    @Test
    void searchJobs_findsByKeyword() {
        // Arrange
        Job job = new Job();
        job.setId(1L);
        job.setTitle("Software Engineer");

        when(jobRepository.selectList(any())).thenReturn(List.of(job));

        // Act
        List<JobDTO> result = jobService.searchJobs("Software");

        // Assert
        assertThat(result).hasSize(1);
        verify(jobRepository).selectList(any());
    }

    @Test
    void getStatistics_returnsCorrectCounts() {
        // Arrange
        when(jobRepository.selectCount(null)).thenReturn(100L);
        when(jobRepository.countByStatus(1)).thenReturn(20L);
        when(jobRepository.countByStatus(2)).thenReturn(50L);
        when(jobRepository.countByStatus(3)).thenReturn(10L);
        when(jobRepository.countByStatus(4)).thenReturn(20L);

        // Act
        var stats = jobService.getStatistics();

        // Assert
        assertThat(stats.get("totalJobs")).isEqualTo(100L);
        assertThat(stats.get("openJobs")).isEqualTo(50L);
    }
}