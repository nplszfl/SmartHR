package com.smarthr.scheduling.service;

import com.smarthr.common.exception.BusinessException;
import com.smarthr.scheduling.dto.AvailabilityDTO;
import com.smarthr.scheduling.dto.AvailabilityRequest;
import com.smarthr.scheduling.dto.ShiftDTO;
import com.smarthr.scheduling.dto.ShiftRequest;
import com.smarthr.scheduling.model.EmployeeAvailability;
import com.smarthr.scheduling.model.Shift;
import com.smarthr.scheduling.repository.EmployeeAvailabilityRepository;
import com.smarthr.scheduling.repository.ScheduleConflictRepository;
import com.smarthr.scheduling.repository.ShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchedulingServiceTest {

    @Mock
    private EmployeeAvailabilityRepository availabilityRepository;

    @Mock
    private ShiftRepository shiftRepository;

    @Mock
    private ScheduleConflictRepository conflictRepository;

    private SchedulingService schedulingService;

    @BeforeEach
    void setUp() {
        schedulingService = new SchedulingService(availabilityRepository, shiftRepository, conflictRepository);
    }

    // ==================== Availability Tests ====================

    @Test
    void createAvailability_withValidRequest_returnsAvailability() {
        // Arrange
        AvailabilityRequest request = new AvailabilityRequest();
        request.setEmployeeId(1L);
        request.setDayOfWeek(1);
        request.setStartTime(LocalTime.of(9, 0));
        request.setEndTime(LocalTime.of(17, 0));
        request.setAvailabilityType("available");

        when(availabilityRepository.insert(any(EmployeeAvailability.class))).thenReturn(1);

        // Act
        AvailabilityDTO result = schedulingService.createAvailability(request);

        // Assert
        assertThat(result.getEmployeeId()).isEqualTo(1L);
        assertThat(result.getDayOfWeek()).isEqualTo(1);
        assertThat(result.getAvailabilityType()).isEqualTo("available");
        verify(availabilityRepository).insert(any(EmployeeAvailability.class));
    }

    @Test
    void getAvailabilityByEmployee_returnsAvailabilityList() {
        // Arrange
        Long employeeId = 1L;
        EmployeeAvailability availability = new EmployeeAvailability();
        availability.setId(1L);
        availability.setEmployeeId(employeeId);
        availability.setDayOfWeek(1);
        availability.setStartTime(LocalTime.of(9, 0));
        availability.setEndTime(LocalTime.of(17, 0));

        when(availabilityRepository.findByEmployeeId(employeeId)).thenReturn(List.of(availability));

        // Act
        List<AvailabilityDTO> result = schedulingService.getAvailabilityByEmployee(employeeId);

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEmployeeId()).isEqualTo(employeeId);
    }

    @Test
    void updateAvailability_notFound_throwsException() {
        // Arrange
        Long id = 999L;
        AvailabilityRequest request = new AvailabilityRequest();
        request.setDayOfWeek(2);
        request.setStartTime(LocalTime.of(10, 0));
        request.setEndTime(LocalTime.of(18, 0));

        when(availabilityRepository.selectById(id)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> schedulingService.updateAvailability(id, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Availability not found");
    }

    // ==================== Shift Tests ====================

    @Test
    void createShift_withValidRequest_returnsShift() {
        // Arrange
        ShiftRequest request = new ShiftRequest();
        request.setEmployeeId(1L);
        request.setShiftDate(LocalDate.now());
        request.setStartTime(LocalTime.of(9, 0));
        request.setEndTime(LocalTime.of(17, 0));
        request.setShiftType("morning");
        request.setDepartment("Engineering");

        when(shiftRepository.insert(any(Shift.class))).thenReturn(1);
        when(shiftRepository.findOverlappingShifts(any(), any(), any(), any())).thenReturn(List.of());

        // Act
        ShiftDTO result = schedulingService.createShift(request);

        // Assert
        assertThat(result.getEmployeeId()).isEqualTo(1L);
        assertThat(result.getShiftType()).isEqualTo("morning");
        assertThat(result.getStatus()).isEqualTo("scheduled");
        verify(shiftRepository).insert(any(Shift.class));
    }

    @Test
    void getShiftById_notFound_throwsException() {
        // Arrange
        Long shiftId = 999L;
        when(shiftRepository.selectById(shiftId)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> schedulingService.getShiftById(shiftId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Shift not found");
    }

    @Test
    void getShiftsByDate_returnsShiftsForDate() {
        // Arrange
        LocalDate date = LocalDate.now();
        Shift shift = new Shift();
        shift.setId(1L);
        shift.setEmployeeId(1L);
        shift.setShiftDate(date);
        shift.setStartTime(LocalTime.of(9, 0));
        shift.setEndTime(LocalTime.of(17, 0));
        shift.setStatus("scheduled");

        when(shiftRepository.findByShiftDate(date)).thenReturn(List.of(shift));

        // Act
        List<ShiftDTO> result = schedulingService.getShiftsByDate(date);

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getShiftDate()).isEqualTo(date);
    }

    @Test
    void updateShiftStatus_updatesStatus() {
        // Arrange
        Long shiftId = 1L;
        Shift existingShift = new Shift();
        existingShift.setId(shiftId);
        existingShift.setEmployeeId(1L);
        existingShift.setStatus("scheduled");

        when(shiftRepository.selectById(shiftId)).thenReturn(existingShift);
        when(shiftRepository.updateById(any(Shift.class))).thenReturn(1);

        // Act
        ShiftDTO result = schedulingService.updateShiftStatus(shiftId, "completed");

        // Assert
        assertThat(result.getStatus()).isEqualTo("completed");
        verify(shiftRepository).updateById(any(Shift.class));
    }

    @Test
    void deleteShift_deletesSuccessfully() {
        // Arrange
        Long shiftId = 1L;
        when(shiftRepository.deleteById(shiftId)).thenReturn(1);

        // Act
        schedulingService.deleteShift(shiftId);

        // Assert
        verify(shiftRepository).deleteById(shiftId);
    }

    // ==================== Conflict Resolution Tests ====================

    @Test
    void resolveConflict_notFound_throwsException() {
        // Arrange
        Long conflictId = 999L;
        when(conflictRepository.selectById(conflictId)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> schedulingService.resolveConflict(conflictId, "Adjusted schedule"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Conflict not found");
    }

    @Test
    void getUnresolvedConflicts_returnsAllUnresolved() {
        // Arrange
        com.smarthr.scheduling.model.ScheduleConflict conflict = new com.smarthr.scheduling.model.ScheduleConflict();
        conflict.setId(1L);
        conflict.setEmployeeId(1L);
        conflict.setConflictType("overlap");
        conflict.setSeverity("high");
        conflict.setStatus("detected");

        when(conflictRepository.findUnresolved()).thenReturn(List.of(conflict));

        // Act
        var result = schedulingService.getUnresolvedConflicts();

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getConflictType()).isEqualTo("overlap");
    }
}