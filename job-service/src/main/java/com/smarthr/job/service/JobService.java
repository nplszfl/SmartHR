package com.smarthr.job.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smarthr.job.dto.JobDTO;
import com.smarthr.job.dto.JobRequest;
import com.smarthr.job.model.Job;
import com.smarthr.job.repository.JobRepository;
import com.smarthr.common.dto.PageResponse;
import com.smarthr.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class JobService {
    private final JobRepository jobRepository;

    public JobDTO create(JobRequest request) {
        // Validate salary range
        if (request.getSalaryMin() != null && request.getSalaryMax() != null) {
            if (request.getSalaryMax().compareTo(request.getSalaryMin()) < 0) {
                throw new BusinessException(400, "Maximum salary must be greater than minimum salary");
            }
        }
        
        // Validate status
        if (request.getStatus() != null && (request.getStatus() < 1 || request.getStatus() > 4)) {
            throw new BusinessException(400, "Invalid status. Must be 1 (draft), 2 (open), 3 (paused), or 4 (closed)");
        }
        
        Job job = new Job();
        job.setTitle(request.getTitle());
        job.setDepartment(request.getDepartment());
        job.setLocation(request.getLocation());
        job.setEmploymentType(request.getEmploymentType());
        job.setDescription(request.getDescription());
        job.setRequirements(request.getRequirements());
        job.setResponsibilities(request.getResponsibilities());
        job.setSalaryMin(request.getSalaryMin());
        job.setSalaryMax(request.getSalaryMax());
        job.setCurrency(request.getCurrency());
        job.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        job.setPostedBy(request.getPostedBy());
        job.setBenefits(request.getBenefits());
        job.setRemoteOption(request.getRemoteOption());
        job.setApplicationCount(0);
        
        jobRepository.insert(job);
        return toDTO(job);
    }

    public JobDTO update(Long id, JobRequest request) {
        Job job = jobRepository.selectById(id);
        if (job == null) {
            throw new BusinessException(404, "Job not found");
        }
        
        job.setTitle(request.getTitle());
        job.setDepartment(request.getDepartment());
        job.setLocation(request.getLocation());
        job.setEmploymentType(request.getEmploymentType());
        job.setDescription(request.getDescription());
        job.setRequirements(request.getRequirements());
        job.setResponsibilities(request.getResponsibilities());
        job.setSalaryMin(request.getSalaryMin());
        job.setSalaryMax(request.getSalaryMax());
        job.setCurrency(request.getCurrency());
        if (request.getStatus() != null) job.setStatus(request.getStatus());
        if (request.getPostedBy() != null) job.setPostedBy(request.getPostedBy());
        job.setBenefits(request.getBenefits());
        job.setRemoteOption(request.getRemoteOption());
        
        jobRepository.updateById(job);
        return toDTO(job);
    }

    public void delete(Long id) {
        jobRepository.deleteById(id);
    }

    public JobDTO getById(Long id) {
        Job job = jobRepository.selectById(id);
        if (job == null) {
            throw new BusinessException(404, "Job not found");
        }
        return toDTO(job);
    }

    public PageResponse<JobDTO> list(Integer page, Integer size, Integer status, String department, String location) {
        Page<Job> pageParam = new Page<>(page, size);
        IPage<Job> result = jobRepository.findByConditions(pageParam, status, department, location);
        
        List<JobDTO> records = result.getRecords().stream().map(this::toDTO).toList();
        return PageResponse.of(result.getTotal(), page, size, records);
    }

    public List<JobDTO> getByStatus(Integer status) {
        return jobRepository.findByStatus(status).stream().map(this::toDTO).toList();
    }

    public List<JobDTO> getByDepartment(String department) {
        return jobRepository.findByDepartment(department).stream().map(this::toDTO).toList();
    }

    public List<JobDTO> getByLocation(String location) {
        return jobRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Job>()
                .eq(Job::getLocation, location)
                .orderByDesc(Job::getCreateTime)
        ).stream().map(this::toDTO).toList();
    }

    public List<JobDTO> getByLocationAndStatus(String location, Integer status) {
        return jobRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Job>()
                .eq(Job::getLocation, location)
                .eq(status != null, Job::getStatus, status)
                .orderByDesc(Job::getCreateTime)
        ).stream().map(this::toDTO).toList();
    }

    public void updateStatus(Long id, Integer status) {
        Job job = jobRepository.selectById(id);
        if (job == null) {
            throw new BusinessException(404, "Job not found");
        }
        job.setStatus(status);
        if (status == 2) { // published
            job.setPublishedAt(LocalDateTime.now());
        } else if (status == 4) { // closed
            job.setClosedAt(LocalDateTime.now());
        }
        jobRepository.updateById(job);
    }

    public void incrementApplicationCount(Long id) {
        Job job = jobRepository.selectById(id);
        if (job != null) {
            job.setApplicationCount(job.getApplicationCount() + 1);
            jobRepository.updateById(job);
        }
    }

    public Long countByStatus(Integer status) {
        return jobRepository.countByStatus(status);
    }

    public Long countAll() {
        return jobRepository.selectCount(null);
    }

    public List<JobDTO> getActiveJobs() {
        return jobRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Job>()
                .eq(Job::getStatus, 2)
                .orderByDesc(Job::getCreateTime)
        ).stream().map(this::toDTO).toList();
    }

    public List<JobDTO> searchJobs(String keyword) {
        return jobRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Job>()
                .like(Job::getTitle, keyword)
                .or()
                .like(Job::getDescription, keyword)
                .orderByDesc(Job::getCreateTime)
        ).stream().map(this::toDTO).toList();
    }

    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalJobs", jobRepository.selectCount(null));
        stats.put("draftJobs", countByStatus(1));
        stats.put("openJobs", countByStatus(2));
        stats.put("pausedJobs", countByStatus(3));
        stats.put("closedJobs", countByStatus(4));
        return stats;
    }

    private JobDTO toDTO(Job job) {
        JobDTO dto = new JobDTO();
        dto.setId(job.getId());
        dto.setTitle(job.getTitle());
        dto.setDepartment(job.getDepartment());
        dto.setLocation(job.getLocation());
        dto.setEmploymentType(job.getEmploymentType());
        dto.setDescription(job.getDescription());
        dto.setRequirements(job.getRequirements());
        dto.setResponsibilities(job.getResponsibilities());
        dto.setSalaryMin(job.getSalaryMin());
        dto.setSalaryMax(job.getSalaryMax());
        dto.setCurrency(job.getCurrency());
        dto.setStatus(job.getStatus());
        dto.setPostedBy(job.getPostedBy());
        dto.setPublishedAt(job.getPublishedAt());
        dto.setClosedAt(job.getClosedAt());
        dto.setApplicationCount(job.getApplicationCount());
        dto.setBenefits(job.getBenefits());
        dto.setRemoteOption(job.getRemoteOption());
        dto.setCreateTime(job.getCreateTime());
        return dto;
    }
}