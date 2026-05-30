package com.smarthr.candidate.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smarthr.candidate.dto.CandidateDTO;
import com.smarthr.candidate.dto.CandidateRequest;
import com.smarthr.candidate.model.Candidate;
import com.smarthr.candidate.repository.CandidateRepository;
import com.smarthr.common.dto.PageResponse;
import com.smarthr.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CandidateService {
    private final CandidateRepository candidateRepository;

    public CandidateDTO create(CandidateRequest request) {
        Candidate candidate = new Candidate();
        candidate.setName(request.getName());
        candidate.setEmail(request.getEmail());
        candidate.setPhone(request.getPhone());
        candidate.setResumeUrl(request.getResumeUrl());
        candidate.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        candidate.setJobId(request.getJobId());
        candidate.setEducation(request.getEducation());
        candidate.setExperienceYears(request.getExperienceYears());
        candidate.setSkills(request.getSkills());
        candidate.setSource(request.getSource());
        candidate.setNotes(request.getNotes());
        candidate.setAppliedAt(LocalDateTime.now());
        candidate.setInterviewerId(request.getInterviewerId());
        
        candidateRepository.insert(candidate);
        return toDTO(candidate);
    }

    public CandidateDTO update(Long id, CandidateRequest request) {
        Candidate candidate = candidateRepository.selectById(id);
        if (candidate == null) {
            throw new BusinessException(404, "Candidate not found");
        }
        
        candidate.setName(request.getName());
        candidate.setEmail(request.getEmail());
        candidate.setPhone(request.getPhone());
        candidate.setResumeUrl(request.getResumeUrl());
        if (request.getStatus() != null) candidate.setStatus(request.getStatus());
        if (request.getJobId() != null) candidate.setJobId(request.getJobId());
        candidate.setEducation(request.getEducation());
        candidate.setExperienceYears(request.getExperienceYears());
        candidate.setSkills(request.getSkills());
        candidate.setSource(request.getSource());
        candidate.setNotes(request.getNotes());
        if (request.getInterviewerId() != null) candidate.setInterviewerId(request.getInterviewerId());
        
        candidateRepository.updateById(candidate);
        return toDTO(candidate);
    }

    public void delete(Long id) {
        candidateRepository.deleteById(id);
    }

    public CandidateDTO getById(Long id) {
        Candidate candidate = candidateRepository.selectById(id);
        if (candidate == null) {
            throw new BusinessException(404, "Candidate not found");
        }
        return toDTO(candidate);
    }

    public PageResponse<CandidateDTO> list(Integer page, Integer size, Integer status, Long jobId, String source) {
        Page<Candidate> pageParam = new Page<>(page, size);
        IPage<Candidate> result = candidateRepository.findByConditions(pageParam, status, jobId, source, null, null);
        
        List<CandidateDTO> records = result.getRecords().stream().map(this::toDTO).toList();
        return PageResponse.of(result.getTotal(), page, size, records);
    }

    public List<CandidateDTO> getByJobId(Long jobId) {
        return candidateRepository.findByJobId(jobId).stream().map(this::toDTO).toList();
    }

    public List<CandidateDTO> getByStatus(Integer status) {
        return candidateRepository.findByStatus(status).stream().map(this::toDTO).toList();
    }

    public void updateStatus(Long id, Integer status) {
        Candidate candidate = candidateRepository.selectById(id);
        if (candidate == null) {
            throw new BusinessException(404, "Candidate not found");
        }
        candidate.setStatus(status);
        candidateRepository.updateById(candidate);
    }

    public Long countByStatus(Integer status) {
        return candidateRepository.countByStatus(status);
    }

    public Long countAll() {
        return candidateRepository.selectCount(null);
    }

    public Long countByJob(Long jobId) {
        return candidateRepository.findByJobId(jobId).stream().count();
    }

    public Long countBySource(String source) {
        return candidateRepository.countBySource(source);
    }

    public Map<String, Long> countAllBySource() {
        Map<String, Long> result = new HashMap<>();
        List<Map<String, Object>> groupResult = candidateRepository.countGroupBySource();
        for (Map<String, Object> row : groupResult) {
            String source = row.get("source") != null ? row.get("source").toString() : "Other";
            Long count = ((Number) row.get("count")).longValue();
            result.put(source, count);
        }
        return result;
    }

    public List<CandidateDTO> getBySource(String source) {
        return candidateRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Candidate>()
                .eq(Candidate::getSource, source)
        ).stream().map(this::toDTO).toList();
    }

    public List<CandidateDTO> searchByName(String name) {
        return candidateRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Candidate>()
                .like(Candidate::getName, name)
        ).stream().map(this::toDTO).toList();
    }

    public List<CandidateDTO> getRecentApplicants(int days) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(days);
        return candidateRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Candidate>()
                .ge(Candidate::getAppliedAt, cutoff)
                .orderByDesc(Candidate::getAppliedAt)
        ).stream().map(this::toDTO).toList();
    }

    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCandidates", candidateRepository.selectCount(null));
        stats.put("newApplicants", countByStatus(1));
        stats.put("screening", countByStatus(2));
        stats.put("interviewing", countByStatus(3));
        stats.put("offerExtended", countByStatus(4));
        stats.put("hired", countByStatus(5));
        stats.put("rejected", countByStatus(6));
        return stats;
    }

    /**
     * Bulk update candidate status
     */
    @Transactional
    public int bulkUpdateStatus(List<Long> ids, Integer status) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Long id : ids) {
            Candidate candidate = candidateRepository.selectById(id);
            if (candidate != null) {
                candidate.setStatus(status);
                candidateRepository.updateById(candidate);
                count++;
            }
        }
        return count;
    }

    /**
     * Check for duplicate candidates by email
     */
    public boolean isDuplicateEmail(String email, Long excludeId) {
        var wrapper = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Candidate>()
            .eq(Candidate::getEmail, email);
        if (excludeId != null) {
            wrapper.ne(Candidate::getId, excludeId);
        }
        return candidateRepository.selectCount(wrapper) > 0;
    }

    /**
     * Get all duplicate candidates grouped by email
     */
    public Map<String, List<CandidateDTO>> findDuplicateCandidates() {
        Map<String, List<CandidateDTO>> duplicates = new HashMap<>();
        List<Candidate> candidates = candidateRepository.selectList(null);
        Map<String, List<Candidate>> grouped = candidates.stream()
            .filter(c -> c.getEmail() != null)
            .collect(Collectors.groupingBy(Candidate::getEmail));
        
        for (Map.Entry<String, List<Candidate>> entry : grouped.entrySet()) {
            if (entry.getValue().size() > 1) {
                duplicates.put(entry.getKey(), entry.getValue().stream().map(this::toDTO).toList());
            }
        }
        return duplicates;
    }

    private CandidateDTO toDTO(Candidate candidate) {
        CandidateDTO dto = new CandidateDTO();
        dto.setId(candidate.getId());
        dto.setName(candidate.getName());
        dto.setEmail(candidate.getEmail());
        dto.setPhone(candidate.getPhone());
        dto.setResumeUrl(candidate.getResumeUrl());
        dto.setStatus(candidate.getStatus());
        dto.setJobId(candidate.getJobId());
        dto.setEducation(candidate.getEducation());
        dto.setExperienceYears(candidate.getExperienceYears());
        dto.setSkills(candidate.getSkills());
        dto.setSource(candidate.getSource());
        dto.setNotes(candidate.getNotes());
        dto.setAppliedAt(candidate.getAppliedAt());
        dto.setInterviewerId(candidate.getInterviewerId());
        dto.setCreateTime(candidate.getCreateTime());
        return dto;
    }
}