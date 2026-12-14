package com.example.growth.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ExportDtos {

    private ExportDtos() {
    }

    public record ExportPayload(
            int version,
            LocalDateTime exportedAt,
            List<ExportDimension> dimensions
    ) {
    }

    public record ExportDimension(
            Long id,
            String name,
            String description,
            String color,
            Integer sortOrder,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            List<ExportGoal> goals
    ) {
    }

    public record ExportGoal(
            Long id,
            Long dimensionId,
            String title,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            Boolean closed,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            List<ExportMeasure> measures,
            List<ExportReview> reviews
    ) {
    }

    public record ExportMeasure(
            Long id,
            Long goalId,
            String content,
            String unit,
            Integer targetCount,
            Integer completedCount,
            Integer sortOrder,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record ExportReview(
            Long id,
            Long goalId,
            String content,
            String adjustment,
            LocalDate reviewDate,
            String status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }
}
