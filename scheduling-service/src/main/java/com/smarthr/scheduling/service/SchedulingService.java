package com.smarthr.scheduling.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smarthr.common.dto.PageResponse;
import com.smarthr.common.exception.BusinessException;
import com.smarthr.scheduling.dto.*;
import com.smarthr.scheduling.model.EmployeeAvailability;
import com.smarthr.scheduling.model.ScheduleConflict;
import com.smarthr.scheduling.model.Shift;
import com.smarthr.scheduling.repository.EmployeeAvailabilityRepository;
import com.smarthr.scheduling.repository.ScheduleConflictRepository;
import com.smarthr.scheduling.repository.ShiftRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SchedulingService {

    private final EmployeeAvailabilityRepository availabilityRepository;
    private final ShiftRepository shiftRepository;
    private final ScheduleConflictRepository conflictRepository;

    // ==================== Employee Availability Management ====================

    @Transactional
    public AvailabilityDTO createAvailability(AvailabilityRequest request) {
        EmployeeAvailability availability = new EmployeeAvailability();
        availability.setEmployeeId(request.getEmployeeId());
        availability.setDayOfWeek(request.getDayOfWeek());
        availability.setStartTime(request.getStartTime());
        availability.setEndTime(request.getEndTime());
        availability.setAvailabilityType(request.getAvailabilityType());
        availability.setNotes(request.getNotes());
        
        availabilityRepository.insert(availability);
        log.info("Created availability for employee {}", request.getEmployeeId());
        return toAvailabilityDTO(availability);
    }

    public List<AvailabilityDTO> getAvailabilityByEmployee(Long employeeId) {
        return availabilityRepository.findByEmployeeId(employeeId)
                .stream().map(this::toAvailabilityDTO).collect(Collectors.toList());
    }

    public List<AvailabilityDTO> getAvailabilityByDayOfWeek(Integer dayOfWeek) {
        return availabilityRepository.findByDayOfWeek(dayOfWeek)
                .stream().map(this::toAvailabilityDTO).collect(Collectors.toList());
    }

    @Transactional
    public AvailabilityDTO updateAvailability(Long id, AvailabilityRequest request) {
        EmployeeAvailability availability = availabilityRepository.selectById(id);
        if (availability == null) {
            throw new BusinessException(404, "Availability not found");
        }
        
        availability.setDayOfWeek(request.getDayOfWeek());
        availability.setStartTime(request.getStartTime());
        availability.setEndTime(request.getEndTime());
        availability.setAvailabilityType(request.getAvailabilityType());
        availability.setNotes(request.getNotes());
        
        availabilityRepository.updateById(availability);
        log.info("Updated availability {}", id);
        return toAvailabilityDTO(availability);
    }

    @Transactional
    public void deleteAvailability(Long id) {
        availabilityRepository.deleteById(id);
        log.info("Deleted availability {}", id);
    }

    /**
     * Delete availability by employee
     */
    @Transactional
    public int deleteAvailabilityByEmployee(Long employeeId) {
        List<EmployeeAvailability> availabilities = availabilityRepository.findByEmployeeId(employeeId);
        for (EmployeeAvailability availability : availabilities) {
            availabilityRepository.deleteById(availability.getId());
        }
        return availabilities.size();
    }

    /**
     * Bulk create availability entries
     */
    @Transactional
    public List<AvailabilityDTO> bulkCreateAvailability(List<AvailabilityRequest> requests) {
        List<AvailabilityDTO> results = new ArrayList<>();
        for (AvailabilityRequest request : requests) {
            EmployeeAvailability availability = new EmployeeAvailability();
            availability.setEmployeeId(request.getEmployeeId());
            availability.setDayOfWeek(request.getDayOfWeek());
            availability.setStartTime(request.getStartTime());
            availability.setEndTime(request.getEndTime());
            availability.setAvailabilityType(request.getAvailabilityType());
            availability.setNotes(request.getNotes());
            availabilityRepository.insert(availability);
            results.add(toAvailabilityDTO(availability));
        }
        return results;
    }

    // ==================== Shift Management ====================

    @Transactional
    public ShiftDTO createShift(ShiftRequest request) {
        Shift shift = new Shift();
        shift.setEmployeeId(request.getEmployeeId());
        shift.setShiftDate(request.getShiftDate());
        shift.setStartTime(request.getStartTime());
        shift.setEndTime(request.getEndTime());
        shift.setShiftType(request.getShiftType());
        shift.setStatus("scheduled");
        shift.setDepartment(request.getDepartment());
        shift.setNotes(request.getNotes());
        shift.setPriority(request.getPriority());
        
        shiftRepository.insert(shift);
        
        // Check for conflicts after creating shift
        detectAndCreateConflicts(shift);
        
        log.info("Created shift for employee {} on {}", request.getEmployeeId(), request.getShiftDate());
        return toShiftDTO(shift);
    }

    public ShiftDTO getShiftById(Long id) {
        Shift shift = shiftRepository.selectById(id);
        if (shift == null) {
            throw new BusinessException(404, "Shift not found");
        }
        return toShiftDTO(shift);
    }

    public List<ShiftDTO> getShiftsByEmployee(Long employeeId) {
        return shiftRepository.findByEmployeeId(employeeId)
                .stream().map(this::toShiftDTO).collect(Collectors.toList());
    }

    public List<ShiftDTO> getShiftsByDate(LocalDate date) {
        return shiftRepository.findByShiftDate(date)
                .stream().map(this::toShiftDTO).collect(Collectors.toList());
    }

    public PageResponse<ShiftDTO> getShiftsByDateRange(Long employeeId, LocalDate startDate, 
                                                        LocalDate endDate, int page, int size) {
        Page<Shift> pageParam = new Page<>(page, size);
        List<Shift> shifts = employeeId != null 
                ? shiftRepository.findByEmployeeIdAndDateRange(employeeId, startDate, endDate)
                : shiftRepository.findByDepartmentAndDateRange(null, startDate, endDate);
        
        int total = shifts.size();
        int start = (page - 1) * size;
        int end = Math.min(start + size, total);
        
        List<ShiftDTO> dtos = shifts.subList(start, end).stream()
                .map(this::toShiftDTO).collect(Collectors.toList());
        
        return PageResponse.of((long) total, page, size, dtos);
    }

    @Transactional
    public ShiftDTO updateShift(Long id, ShiftRequest request) {
        Shift shift = shiftRepository.selectById(id);
        if (shift == null) {
            throw new BusinessException(404, "Shift not found");
        }
        
        shift.setShiftDate(request.getShiftDate());
        shift.setStartTime(request.getStartTime());
        shift.setEndTime(request.getEndTime());
        shift.setShiftType(request.getShiftType());
        shift.setDepartment(request.getDepartment());
        shift.setNotes(request.getNotes());
        shift.setPriority(request.getPriority());
        
        shiftRepository.updateById(shift);
        
        // Re-check for conflicts
        detectAndCreateConflicts(shift);
        
        log.info("Updated shift {}", id);
        return toShiftDTO(shift);
    }

    @Transactional
    public void deleteShift(Long id) {
        shiftRepository.deleteById(id);
        log.info("Deleted shift {}", id);
    }

    @Transactional
    public ShiftDTO updateShiftStatus(Long id, String status) {
        Shift shift = shiftRepository.selectById(id);
        if (shift == null) {
            throw new BusinessException(404, "Shift not found");
        }
        shift.setStatus(status);
        shiftRepository.updateById(shift);
        log.info("Updated shift {} status to {}", id, status);
        return toShiftDTO(shift);
    }

    /**
     * Cancel a shift
     */
    @Transactional
    public ShiftDTO cancelShift(Long id) {
        return updateShiftStatus(id, "cancelled");
    }

    /**
     * Get shift count by employee in date range
     */
    public Map<Long, Long> countShiftsByEmployee(LocalDate startDate, LocalDate endDate) {
        List<Shift> shifts = shiftRepository.findByDepartmentAndDateRange(null, startDate, endDate);
        return shifts.stream()
            .collect(Collectors.groupingBy(Shift::getEmployeeId, Collectors.counting()));
    }

    /**
     * Bulk create shifts
     */
    @Transactional
    public List<ShiftDTO> bulkCreateShifts(List<ShiftRequest> requests) {
        List<ShiftDTO> results = new ArrayList<>();
        for (ShiftRequest request : requests) {
            Shift shift = new Shift();
            shift.setEmployeeId(request.getEmployeeId());
            shift.setShiftDate(request.getShiftDate());
            shift.setStartTime(request.getStartTime());
            shift.setEndTime(request.getEndTime());
            shift.setShiftType(request.getShiftType());
            shift.setStatus("scheduled");
            shift.setDepartment(request.getDepartment());
            shift.setNotes(request.getNotes());
            shift.setPriority(request.getPriority());
            shiftRepository.insert(shift);
            results.add(toShiftDTO(shift));
        }
        return results;
    }

    // ==================== Smart Scheduling Algorithm ====================

    @Transactional
    public ScheduleResponse generateSchedule(ScheduleRequest request) {
        List<Shift> generatedShifts = new ArrayList<>();
        List<ConflictDTO> allConflicts = new ArrayList<>();
        
        LocalDate currentDate = request.getStartDate();
        while (!currentDate.isAfter(request.getEndDate())) {
            int dayOfWeek = currentDate.getDayOfWeek().getValue();
            
            List<Shift> dailyShifts = generateShiftsForDay(currentDate, dayOfWeek, request);
            generatedShifts.addAll(dailyShifts);
            
            currentDate = currentDate.plusDays(1);
        }
        
        // Batch insert shifts
        for (Shift shift : generatedShifts) {
            shiftRepository.insert(shift);
            List<ConflictDTO> conflicts = detectAndCreateConflicts(shift);
            allConflicts.addAll(conflicts);
        }
        
        log.info("Generated {} shifts with {} conflicts", generatedShifts.size(), allConflicts.size());
        
        return ScheduleResponse.builder()
                .shifts(generatedShifts.stream().map(this::toShiftDTO).collect(Collectors.toList()))
                .totalShifts(generatedShifts.size())
                .conflictsDetected(allConflicts.size())
                .conflicts(allConflicts)
                .build();
    }

    private List<Shift> generateShiftsForDay(LocalDate date, int dayOfWeek, ScheduleRequest request) {
        List<Shift> shifts = new ArrayList<>();
        
        // Get available employees for this day
        List<EmployeeAvailability> availabilities = availabilityRepository.findByDayOfWeek(dayOfWeek);
        
        // Filter by department if specified
        if (request.getDepartment() != null) {
            availabilities = availabilities.stream()
                    .filter(a -> "available".equals(a.getAvailabilityType()) || "preferred".equals(a.getAvailabilityType()))
                    .collect(Collectors.toList());
        }
        
        // Filter by specific employees if specified
        if (request.getEmployeeIds() != null && !request.getEmployeeIds().isEmpty()) {
            availabilities = availabilities.stream()
                    .filter(a -> request.getEmployeeIds().contains(a.getEmployeeId()))
                    .collect(Collectors.toList());
        }
        
        // Sort by preference (preferred first, then available)
        availabilities.sort((a, b) -> {
            if ("preferred".equals(a.getAvailabilityType()) && !"preferred".equals(b.getAvailabilityType())) {
                return -1;
            }
            if (!"preferred".equals(a.getAvailabilityType()) && "preferred".equals(b.getAvailabilityType())) {
                return 1;
            }
            return 0;
        });
        
        // Create shifts based on availability
        for (EmployeeAvailability availability : availabilities) {
            Shift shift = new Shift();
            shift.setEmployeeId(availability.getEmployeeId());
            shift.setShiftDate(date);
            shift.setStartTime(availability.getStartTime());
            shift.setEndTime(availability.getEndTime());
            shift.setShiftType(determineShiftType(availability.getStartTime(), availability.getEndTime()));
            shift.setStatus("scheduled");
            shift.setDepartment(request.getDepartment());
            shift.setPriority(3);
            
            // Check for existing shifts and conflicts
            List<Shift> overlapping = findOverlappingShifts(shift);
            if (overlapping.isEmpty()) {
                shifts.add(shift);
            }
        }
        
        return shifts;
    }

    private String determineShiftType(LocalTime start, LocalTime end) {
        int startHour = start.getHour();
        if (startHour >= 6 && startHour < 12) {
            return "morning";
        } else if (startHour >= 12 && startHour < 18) {
            return "afternoon";
        } else if (startHour >= 18 || startHour < 6) {
            return "night";
        }
        return "custom";
    }

    // ==================== Conflict Detection ====================

    private List<ConflictDTO> detectAndCreateConflicts(Shift shift) {
        List<ConflictDTO> conflicts = new ArrayList<>();
        
        // Find overlapping shifts for the same employee
        List<Shift> overlapping = findOverlappingShifts(shift);
        
        for (Shift existing : overlapping) {
            // Check insufficient rest period (minimum 8 hours between shifts)
            long hoursBetween = ChronoUnit.HOURS.between(existing.getEndTime(), shift.getStartTime());
            if (hoursBetween < 8 && hoursBetween >= 0) {
                ConflictDTO conflict = createConflict(shift, existing, "insufficient_rest", "high");
                conflicts.add(conflict);
            }
            
            // Check double booking
            if (isOverlapping(shift, existing)) {
                ConflictDTO conflict = createConflict(shift, existing, "overlap", "high");
                conflicts.add(conflict);
            }
        }
        
        return conflicts;
    }

    private List<Shift> findOverlappingShifts(Shift shift) {
        return shiftRepository.findOverlappingShifts(
                shift.getEmployeeId(), 
                shift.getShiftDate(),
                shift.getStartTime().toString(),
                shift.getEndTime().toString()
        );
    }

    private boolean isOverlapping(Shift s1, Shift s2) {
        return s1.getStartTime().isBefore(s2.getEndTime()) && s1.getEndTime().isAfter(s2.getStartTime());
    }

    private ConflictDTO createConflict(Shift shift1, Shift shift2, String type, String severity) {
        ScheduleConflict conflict = new ScheduleConflict();
        conflict.setEmployeeId(shift1.getEmployeeId());
        conflict.setShiftId1(shift1.getId());
        conflict.setShiftId2(shift2.getId());
        conflict.setConflictType(type);
        conflict.setSeverity(severity);
        conflict.setStatus("detected");
        
        conflictRepository.insert(conflict);
        
        return toConflictDTO(conflict);
    }

    // ==================== Conflict Management ====================

    public List<ConflictDTO> getUnresolvedConflicts() {
        return conflictRepository.findUnresolved()
                .stream().map(this::toConflictDTO).collect(Collectors.toList());
    }

    public List<ConflictDTO> getConflictsByEmployee(Long employeeId) {
        return conflictRepository.findByEmployeeId(employeeId)
                .stream().map(this::toConflictDTO).collect(Collectors.toList());
    }

    @Transactional
    public ConflictDTO resolveConflict(Long id, String resolution) {
        ScheduleConflict conflict = conflictRepository.selectById(id);
        if (conflict == null) {
            throw new BusinessException(404, "Conflict not found");
        }
        
        conflict.setStatus("resolved");
        conflict.setResolution(resolution);
        conflict.setResolvedAt(LocalDateTime.now());
        
        conflictRepository.updateById(conflict);
        log.info("Resolved conflict {} with resolution: {}", id, resolution);
        
        return toConflictDTO(conflict);
    }

    // ==================== Statistics ====================

    public Map<String, Object> getScheduleStatistics(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> stats = new HashMap<>();
        
        List<Shift> shifts = shiftRepository.findByDepartmentAndDateRange(null, startDate, endDate);
        
        stats.put("totalShifts", shifts.size());
        stats.put("byStatus", shifts.stream().collect(Collectors.groupingBy(Shift::getStatus, Collectors.counting())));
        stats.put("byType", shifts.stream().collect(Collectors.groupingBy(Shift::getShiftType, Collectors.counting())));
        
        long conflictCount = conflictRepository.findUnresolved().size();
        stats.put("unresolvedConflicts", conflictCount);
        
        return stats;
    }

    // ==================== DTO Converters ====================

    private AvailabilityDTO toAvailabilityDTO(EmployeeAvailability availability) {
        AvailabilityDTO dto = new AvailabilityDTO();
        dto.setId(availability.getId());
        dto.setEmployeeId(availability.getEmployeeId());
        dto.setDayOfWeek(availability.getDayOfWeek());
        dto.setStartTime(availability.getStartTime());
        dto.setEndTime(availability.getEndTime());
        dto.setAvailabilityType(availability.getAvailabilityType());
        dto.setNotes(availability.getNotes());
        return dto;
    }

    private ShiftDTO toShiftDTO(Shift shift) {
        ShiftDTO dto = new ShiftDTO();
        dto.setId(shift.getId());
        dto.setEmployeeId(shift.getEmployeeId());
        dto.setShiftDate(shift.getShiftDate());
        dto.setStartTime(shift.getStartTime());
        dto.setEndTime(shift.getEndTime());
        dto.setShiftType(shift.getShiftType());
        dto.setStatus(shift.getStatus());
        dto.setDepartment(shift.getDepartment());
        dto.setNotes(shift.getNotes());
        dto.setPriority(shift.getPriority());
        return dto;
    }

    private ConflictDTO toConflictDTO(ScheduleConflict conflict) {
        ConflictDTO dto = new ConflictDTO();
        dto.setId(conflict.getId());
        dto.setEmployeeId(conflict.getEmployeeId());
        dto.setShiftId1(conflict.getShiftId1());
        dto.setShiftId2(conflict.getShiftId2());
        dto.setConflictType(conflict.getConflictType());
        dto.setSeverity(conflict.getSeverity());
        dto.setStatus(conflict.getStatus());
        dto.setResolution(conflict.getResolution());
        dto.setResolvedAt(conflict.getResolvedAt());
        dto.setCreateTime(conflict.getCreateTime());
        return dto;
    }
}