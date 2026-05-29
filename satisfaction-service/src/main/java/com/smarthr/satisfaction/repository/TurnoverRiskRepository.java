package com.smarthr.satisfaction.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.satisfaction.model.TurnoverRisk;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface TurnoverRiskRepository extends BaseMapper<TurnoverRisk> {
    List<TurnoverRisk> findByEmployeeId(@Param("employeeId") Long employeeId);
    List<TurnoverRisk> findByRiskLevel(@Param("riskLevel") String riskLevel);
    List<TurnoverRisk> findHighRisk();
    List<TurnoverRisk> findDueForReview(@Param("reviewDate") java.time.LocalDate date);
    Long countByRiskLevel(@Param("riskLevel") String riskLevel);
}