package com.smarthr.satisfaction.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.satisfaction.model.SurveyResponse;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDate;
import java.util.List;

public interface SurveyResponseRepository extends BaseMapper<SurveyResponse> {
    List<SurveyResponse> findBySurveyId(@Param("surveyId") Long surveyId);
    List<SurveyResponse> findByQuestionCode(@Param("questionCode") String questionCode);

    // New analytics helpers (added with this change).
    Long countByQuestionCode(@Param("questionCode") String questionCode);
    Double averageScoreByQuestionCode(@Param("questionCode") String questionCode);
    Double averageScoreByQuestionCodeAndDateRange(@Param("questionCode") String questionCode,
                                                  @Param("startDate") LocalDate startDate,
                                                  @Param("endDate") LocalDate endDate);
    Long countPromoters(@Param("questionCode") String questionCode);
    Long countDetractors(@Param("questionCode") String questionCode);
    List<SurveyResponse> findByQuestionCodeAndDateRange(@Param("questionCode") String questionCode,
                                                       @Param("startDate") LocalDate startDate,
                                                       @Param("endDate") LocalDate endDate);
}