package com.smarthr.scheduling.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.scheduling.model.ScheduleConflict;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface ScheduleConflictRepository extends BaseMapper<ScheduleConflict> {
    List<ScheduleConflict> findByEmployeeId(@Param("employeeId") Long employeeId);
    List<ScheduleConflict> findByStatus(@Param("status") String status);
    List<ScheduleConflict> findUnresolved();
    List<ScheduleConflict> findBySeverity(@Param("severity") String severity);
}