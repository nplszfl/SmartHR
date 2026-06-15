package com.smarthr.satisfaction.model;

import lombok.Getter;

/**
 * Engagement survey dimensions with associated weights for the weighted composite score.
 *
 * Weights sum to 1.00 and reflect the relative impact each dimension has on overall
 * employee engagement, as agreed with HR:
 *   WORK_CONTENT          0.20  (day-to-day work is the #1 driver of engagement)
 *   COMPENSATION          0.20  (pay equity is critical for retention)
 *   CAREER_GROWTH         0.15  (employees stay where they can grow)
 *   MANAGEMENT            0.15  (manager quality multiplies every other factor)
 *   WORK_LIFE_BALANCE     0.10  (sustainable pace)
 *   TEAM                  0.10  (immediate peer group)
 *   COMPANY_CULTURE       0.10  (broader organisational health)
 */
@Getter
public enum EngagementDimension {
    WORK_CONTENT(0.20, "Work Content"),
    COMPENSATION(0.20, "Compensation"),
    CAREER_GROWTH(0.15, "Career Growth"),
    MANAGEMENT(0.15, "Management"),
    WORK_LIFE_BALANCE(0.10, "Work-Life Balance"),
    TEAM(0.10, "Team"),
    COMPANY_CULTURE(0.10, "Company Culture");

    private final double weight;
    private final String label;

    EngagementDimension(double weight, String label) {
        this.weight = weight;
        this.label = label;
    }

    public static double totalWeight() {
        double sum = 0.0;
        for (EngagementDimension d : values()) {
            sum += d.weight;
        }
        return sum;
    }
}