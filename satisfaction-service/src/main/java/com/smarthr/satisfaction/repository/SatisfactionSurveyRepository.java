package com.smarthr.satisfaction.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.satisfaction.model.SatisfactionSurvey;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDate;
import java.util.List;

public interface SatisfactionSurveyRepository extends BaseMapper<SatisfactionSurvey> {
    List<SatisfactionSurvey> findByEmployeeId(@Param("employeeId") Long employeeId);
    List<SatisfactionSurvey> findByCategory(@Param("category") String category);
    List<SatisfactionSurvey> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
    List<SatisfactionSurvey> findAnonymousSurveys();
    Double findAverageScoreByCategory(@Param("category") String category);
    Long countByCategory(@Param("category") String category);

    // Department-level analytics (added with this change).
    List<SatisfactionSurvey> findByDepartment(@Param("department") String department);
    List<SatisfactionSurvey> findByDepartmentAndDateRange(@Param("department") String department,
                                                          @Param("startDate") LocalDate startDate,
                                                          @Param("endDate") LocalDate endDate);
    List<String> listDistinctDepartments();
    Long countByDepartment(@Param("department") String department);
    Double findByDepartmentAvgScore(@Param("department") String department);
}