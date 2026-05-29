package com.smarthr.scheduling.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.scheduling.model.EmployeeAvailability;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface EmployeeAvailabilityRepository extends BaseMapper<EmployeeAvailability> {
    List<EmployeeAvailability> findByEmployeeId(@Param("employeeId") Long employeeId);
    List<EmployeeAvailability> findByDayOfWeek(@Param("dayOfWeek") Integer dayOfWeek);
    List<EmployeeAvailability> findByEmployeeIdAndDayOfWeek(@Param("employeeId") Long employeeId, @Param("dayOfWeek") Integer dayOfWeek);
    void deleteByEmployeeId(@Param("employeeId") Long employeeId);
}