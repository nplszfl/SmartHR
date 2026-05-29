package com.smarthr.scheduling.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.scheduling.model.Shift;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDate;
import java.util.List;

public interface ShiftRepository extends BaseMapper<Shift> {
    List<Shift> findByEmployeeId(@Param("employeeId") Long employeeId);
    List<Shift> findByShiftDate(@Param("shiftDate") LocalDate shiftDate);
    List<Shift> findByEmployeeIdAndDateRange(@Param("employeeId") Long employeeId, 
                                              @Param("startDate") LocalDate startDate, 
                                              @Param("endDate") LocalDate endDate);
    List<Shift> findByDepartmentAndDateRange(@Param("department") String department,
                                             @Param("startDate") LocalDate startDate,
                                             @Param("endDate") LocalDate endDate);
    List<Shift> findOverlappingShifts(@Param("employeeId") Long employeeId, 
                                      @Param("shiftDate") LocalDate shiftDate,
                                      @Param("startTime") String startTime,
                                      @Param("endTime") String endTime);
    List<Shift> findByStatus(@Param("status") String status);
}