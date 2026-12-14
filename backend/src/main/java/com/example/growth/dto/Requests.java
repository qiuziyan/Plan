package com.example.growth.dto;

import java.time.LocalDate;
import java.util.List;

public final class Requests {

    private Requests() {
    }

    public record AuthInput(
            String username,
            String password
    ) {
    }

    public record DimensionInput(
            String name,
            String description,
            String color
    ) {
    }

    public record GoalInput(
            Long dimensionId,
            String title,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            Boolean closed
    ) {
    }

    public record MeasureInput(
            String content,
            String unit,
            Integer targetCount,
            Integer completedCount
    ) {
    }

    public record ReviewInput(
            String content,
            String adjustment,
            LocalDate reviewDate,
            String status
    ) {
    }

    public record ReorderInput(List<Long> ids) {
    }
}
