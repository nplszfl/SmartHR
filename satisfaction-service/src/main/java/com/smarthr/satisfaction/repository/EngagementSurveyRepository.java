package com.smarthr.satisfaction.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.satisfaction.model.EngagementSurvey;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface EngagementSurveyRepository extends BaseMapper<EngagementSurvey> {
    /** All rows for an employee, ordered by createdAt desc. */
    List<EngagementSurvey> findByEmployeeId(@Param("employeeId") Long employeeId);

    /** All rows for an employee within a single period. */
    List<EngagementSurvey> findByEmployeeIdAndPeriod(@Param("employeeId") Long employeeId,
                                                     @Param("period") String period);

    /** All rows for a department in a given period. */
    List<EngagementSurvey> findByDepartmentIdAndPeriod(@Param("departmentId") Long departmentId,
                                                        @Param("period") String period);

    /** All rows for a department across multiple periods (e.g. last 6 quarters). */
    List<EngagementSurvey> findByDepartmentIdAndPeriods(@Param("departmentId") Long departmentId,
                                                         @Param("periods") List<String> periods);

    /** Distinct employee ids that have submitted surveys for a given period. */
    List<Long> findDistinctEmployeeIdsByPeriod(@Param("period") String period);
}