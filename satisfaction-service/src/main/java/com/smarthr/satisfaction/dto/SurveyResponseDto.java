package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class SurveyResponseDto implements Serializable {
    private Long id;
    private Long surveyId;
    private String questionCode;
    private String questionText;
    private Integer score;
    private String answer;
    private LocalDateTime submittedAt;
}