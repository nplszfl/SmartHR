package com.smarthr.interview.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smarthr.interview.dto.InterviewDTO;
import com.smarthr.interview.dto.InterviewRequest;
import com.smarthr.interview.model.Interview;
import com.smarthr.interview.repository.InterviewRepository;
import com.smarthr.common.dto.PageResponse;
import com.smarthr.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InterviewService {
    private final InterviewRepository interviewRepository;

    public InterviewDTO create(InterviewRequest request) {
        Interview interview = new Interview();
        interview.setCandidateId(request.getCandidateId());
        interview.setJobId(request.getJobId());
        interview.setInterviewerId(request.getInterviewerId());
        interview.setScheduledAt(request.getScheduledAt());
        interview.setDuration(request.getDuration() != null ? request.getDuration() : 60);
        interview.setLocation(request.getLocation());
        interview.setMeetingLink(request.getMeetingLink());
        interview.setType(request.getType() != null ? request.getType() : 1);
        interview.setStatus(1); // scheduled
        interview.setNotes(request.getNotes());

        interviewRepository.insert(interview);
        return toDTO(interview);
    }

    public InterviewDTO update(Long id, InterviewRequest request) {
        Interview interview = interviewRepository.selectById(id);
        if (interview == null) {
            throw new BusinessException(404, "Interview not found");
        }

        if (request.getCandidateId() != null) interview.setCandidateId(request.getCandidateId());
        if (request.getJobId() != null) interview.setJobId(request.getJobId());
        if (request.getInterviewerId() != null) interview.setInterviewerId(request.getInterviewerId());
        if (request.getScheduledAt() != null) interview.setScheduledAt(request.getScheduledAt());
        if (request.getDuration() != null) interview.setDuration(request.getDuration());
        if (request.getLocation() != null) interview.setLocation(request.getLocation());
        if (request.getMeetingLink() != null) interview.setMeetingLink(request.getMeetingLink());
        if (request.getType() != null) interview.setType(request.getType());
        if (request.getNotes() != null) interview.setNotes(request.getNotes());

        interviewRepository.updateById(interview);
        return toDTO(interview);
    }

    public void delete(Long id) {
        interviewRepository.deleteById(id);
    }

    public InterviewDTO getById(Long id) {
        Interview interview = interviewRepository.selectById(id);
        if (interview == null) {
            throw new BusinessException(404, "Interview not found");
        }
        return toDTO(interview);
    }

    public PageResponse<InterviewDTO> list(Integer page, Integer size, Long candidateId, Long jobId,
                                           Long interviewerId, Integer status, Integer type) {
        Page<Interview> pageParam = new Page<>(page, size);
        IPage<Interview> result = interviewRepository.findByConditions(
                pageParam, candidateId, jobId, interviewerId, status, type);

        List<InterviewDTO> records = result.getRecords().stream().map(this::toDTO).toList();
        return PageResponse.of(result.getTotal(), page, size, records);
    }

    public List<InterviewDTO> getByCandidateId(Long candidateId) {
        return interviewRepository.findByCandidateId(candidateId).stream().map(this::toDTO).toList();
    }

    public List<InterviewDTO> getByJobId(Long jobId) {
        return interviewRepository.findByJobId(jobId).stream().map(this::toDTO).toList();
    }

    public List<InterviewDTO> getByInterviewerId(Long interviewerId) {
        return interviewRepository.findByInterviewerId(interviewerId).stream().map(this::toDTO).toList();
    }

    public List<InterviewDTO> getByStatus(Integer status) {
        return interviewRepository.findByStatus(status).stream().map(this::toDTO).toList();
    }

    public List<InterviewDTO> getUpcoming(int hours) {
        LocalDateTime before = LocalDateTime.now().plusHours(hours);
        return interviewRepository.findUpcoming(before).stream().map(this::toDTO).toList();
    }

    public InterviewDTO startInterview(Long id) {
        Interview interview = interviewRepository.selectById(id);
        if (interview == null) {
            throw new BusinessException(404, "Interview not found");
        }
        interview.setStatus(2); // in-progress
        interview.setStartedAt(LocalDateTime.now());
        interviewRepository.updateById(interview);
        return toDTO(interview);
    }

    public InterviewDTO completeInterview(Long id, Integer rating, String feedback, String recommendation) {
        Interview interview = interviewRepository.selectById(id);
        if (interview == null) {
            throw new BusinessException(404, "Interview not found");
        }
        interview.setStatus(3); // completed
        interview.setEndedAt(LocalDateTime.now());
        if (rating != null) interview.setRating(rating);
        if (feedback != null) interview.setFeedback(feedback);
        if (recommendation != null) interview.setResultRecommendation(recommendation);
        interviewRepository.updateById(interview);
        return toDTO(interview);
    }

    public InterviewDTO cancelInterview(Long id) {
        Interview interview = interviewRepository.selectById(id);
        if (interview == null) {
            throw new BusinessException(404, "Interview not found");
        }
        interview.setStatus(4); // cancelled
        interviewRepository.updateById(interview);
        return toDTO(interview);
    }

    public InterviewDTO rescheduleInterview(Long id, LocalDateTime newScheduledAt) {
        Interview interview = interviewRepository.selectById(id);
        if (interview == null) {
            throw new BusinessException(404, "Interview not found");
        }
        interview.setStatus(5); // rescheduled
        interview.setScheduledAt(newScheduledAt);
        interviewRepository.updateById(interview);
        return toDTO(interview);
    }

    public Long countByStatus(Integer status) {
        return interviewRepository.countByStatus(status);
    }

    public Long countAll() {
        return interviewRepository.selectCount(null);
    }

    public List<InterviewDTO> getTodayInterviews() {
        LocalDateTime startOfDay = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        return interviewRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Interview>()
                .ge(Interview::getScheduledAt, startOfDay)
                .lt(Interview::getScheduledAt, endOfDay)
                .orderByAsc(Interview::getScheduledAt)
        ).stream().map(this::toDTO).toList();
    }

    public List<InterviewDTO> getPastInterviews(int days) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(days);
        return interviewRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Interview>()
                .lt(Interview::getScheduledAt, LocalDateTime.now())
                .orderByDesc(Interview::getScheduledAt)
        ).stream().map(this::toDTO).toList();
    }

    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalInterviews", interviewRepository.selectCount(null));
        stats.put("scheduled", countByStatus(1));
        stats.put("inProgress", countByStatus(2));
        stats.put("completed", countByStatus(3));
        stats.put("cancelled", countByStatus(4));
        stats.put("rescheduled", countByStatus(5));
        return stats;
    }

    /**
     * Get interviews by date range
     */
    public List<InterviewDTO> getByDateRange(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.plusDays(1).atStartOfDay();
        return interviewRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Interview>()
                .ge(Interview::getScheduledAt, start)
                .lt(Interview::getScheduledAt, end)
                .orderByAsc(Interview::getScheduledAt)
        ).stream().map(this::toDTO).collect(Collectors.toList());
    }

    /**
     * Get average rating for an interviewer
     */
    public Double getAverageRating(Long interviewerId) {
        List<Interview> completed = interviewRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Interview>()
                .eq(Interview::getInterviewerId, interviewerId)
                .isNotNull(Interview::getRating)
        );
        if (completed.isEmpty()) {
            return null;
        }
        return completed.stream()
            .filter(i -> i.getRating() != null)
            .mapToInt(Interview::getRating)
            .average()
            .orElse(0.0);
    }

    /**
     * Get interview count by type
     */
    public Map<Integer, Long> countByType() {
        List<Interview> interviews = interviewRepository.selectList(null);
        return interviews.stream()
            .filter(i -> i.getType() != null)
            .collect(Collectors.groupingBy(Interview::getType, Collectors.counting()));
    }

    /**
     * Get interviews by date for a specific interviewer
     */
    public List<InterviewDTO> getByInterviewerAndDate(Long interviewerId, LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        return interviewRepository.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Interview>()
                .eq(Interview::getInterviewerId, interviewerId)
                .ge(Interview::getScheduledAt, start)
                .lt(Interview::getScheduledAt, end)
        ).stream().map(this::toDTO).collect(Collectors.toList());
    }

    /**
     * Bulk update interview status
     */
    @Transactional
    public int bulkUpdateStatus(List<Long> ids, Integer status) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Long id : ids) {
            Interview interview = interviewRepository.selectById(id);
            if (interview != null) {
                interview.setStatus(status);
                interviewRepository.updateById(interview);
                count++;
            }
        }
        return count;
    }

    /**
     * Get hiring recommendation summary for a candidate
     */
    public Map<String, Object> getCandidateHiringSummary(Long candidateId) {
        List<Interview> interviews = interviewRepository.findByCandidateId(candidateId);
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalInterviews", interviews.size());
        
        long completed = interviews.stream().filter(i -> i.getStatus() == 3).count();
        summary.put("completedInterviews", completed);
        
        List<Integer> ratings = interviews.stream()
            .filter(i -> i.getRating() != null)
            .map(Interview::getRating)
            .toList();
        summary.put("ratings", ratings);
        
        if (!ratings.isEmpty()) {
            summary.put("averageRating", ratings.stream().mapToInt(Integer::intValue).average().orElse(0.0));
        }
        
        long strongHires = interviews.stream()
            .filter(i -> "strong_hire".equals(i.getResultRecommendation()))
            .count();
        long noHires = interviews.stream()
            .filter(i -> "no_hire".equals(i.getResultRecommendation()) || "strong_no_hire".equals(i.getResultRecommendation()))
            .count();
        
        summary.put("strongHires", strongHires);
        summary.put("noHires", noHires);
        
        return summary;
    }

    private InterviewDTO toDTO(Interview interview) {
        InterviewDTO dto = new InterviewDTO();
        dto.setId(interview.getId());
        dto.setCandidateId(interview.getCandidateId());
        dto.setJobId(interview.getJobId());
        dto.setInterviewerId(interview.getInterviewerId());
        dto.setScheduledAt(interview.getScheduledAt());
        dto.setDuration(interview.getDuration());
        dto.setLocation(interview.getLocation());
        dto.setMeetingLink(interview.getMeetingLink());
        dto.setType(interview.getType());
        dto.setStatus(interview.getStatus());
        dto.setNotes(interview.getNotes());
        dto.setRating(interview.getRating());
        dto.setFeedback(interview.getFeedback());
        dto.setStartedAt(interview.getStartedAt());
        dto.setEndedAt(interview.getEndedAt());
        dto.setResultRecommendation(interview.getResultRecommendation());
        dto.setCreateTime(interview.getCreateTime());
        return dto;
    }
}