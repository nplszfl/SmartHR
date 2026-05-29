package com.smarthr.satisfaction.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.satisfaction.model.SurveyResponse;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface SurveyResponseRepository extends BaseMapper<SurveyResponse> {
    List<SurveyResponse> findBySurveyId(@Param("surveyId") Long surveyId);
    List<SurveyResponse> findByQuestionCode(@Param("questionCode") String questionCode);
}