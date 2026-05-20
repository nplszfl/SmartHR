package com.smarthr.employee.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smarthr.employee.model.Employee;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDate;
import java.util.List;

public interface EmployeeRepository extends BaseMapper<Employee> {
    IPage<Employee> findByConditions(Page<Employee> page,
                                    @Param("department") String department,
                                    @Param("status") String status,
                                    @Param("position") String position,
                                    @Param("hireDateStart") LocalDate hireDateStart,
                                    @Param("hireDateEnd") LocalDate hireDateEnd);
    
    List<Employee> findByDepartment(@Param("department") String department);
    
    List<Employee> findByStatus(@Param("status") String status);
    
    List<Employee> findByManagerId(@Param("managerId") Long managerId);
    
    List<Employee> findByPosition(@Param("position") String position);
    
    Long countByStatus(@Param("status") String status);
    
    Long countByDepartment(@Param("department") String department);
    
    List<Employee> findOnLeave();
    
    List<Employee> findRecentlyHired(int days);
    
    List<Employee> findDueForReview(int daysFromNow);
}