package com.smarthr.candidate.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeAnalysisResponse {
    private Double matchScore;
    private List<String> skillsMatched;
    private List<String> skillsMissing;
    private String summary;
    private List<String> recommendations;
    private Integer suggestedExperienceLevel;
}