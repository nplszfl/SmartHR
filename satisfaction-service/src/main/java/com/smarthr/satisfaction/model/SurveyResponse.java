package com.smarthr.satisfaction.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_response")
public class SurveyResponse extends BaseEntity {
    private Long surveyId;
    private String questionCode;
    private String questionText;
    private Integer score;
    private String answer;
    private LocalDateTime submittedAt;
}