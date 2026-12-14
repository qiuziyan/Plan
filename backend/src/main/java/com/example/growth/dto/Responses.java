package com.example.growth.dto;

import java.time.LocalDate;
import java.util.List;

public final class Responses {

    private Responses() {
    }

    public record UserView(
            Long id,
            String username
    ) {
    }

    public record DimensionView(
            Long id,
            String name,
            String description,
            String color,
            int goalCount,
            int activeGoalCount,
            int avgProgress,
            LocalDate lastReviewDate
    ) {
    }

    public record GoalView(
            Long id,
            Long dimensionId,
            String title,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            boolean closed,
            int progress,
            String status,
            String statusText,
            int daysLeft,
            int measureCount,
            int achievedMeasureCount
    ) {
    }

    public record MeasureView(
            Long id,
            Long goalId,
            String content,
            String unit,
            int targetCount,
            int completedCount,
            int sortOrder,
            int progress,
            boolean finished
    ) {
    }

    public record ReviewView(
            Long id,
            Long goalId,
            String content,
            String adjustment,
            LocalDate reviewDate,
            String status,
            String statusText
    ) {
    }

    public record GoalDetail(
            Long id,
            Long dimensionId,
            String dimensionName,
            String title,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            boolean closed,
            int progress,
            String status,
            String statusText,
            int daysLeft,
            List<MeasureView> measures,
            List<ReviewView> reviews
    ) {
    }

    public record MeasureMutationView(
            MeasureView measure,
            int goalProgress,
            String goalStatus,
            String goalStatusText
    ) {
    }
}
