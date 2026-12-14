package com.example.growth.service;

import com.example.growth.entity.Goal;
import com.example.growth.entity.Measure;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;

@Component
public class ProgressCalculator {

    public int measureProgress(Measure measure) {
        if (measure.getTargetCount() == null || measure.getTargetCount() <= 0) {
            return 0;
        }
        int completed = measure.getCompletedCount() == null ? 0 : measure.getCompletedCount();
        long progress = (long) completed * 100 / measure.getTargetCount();
        return (int) Math.max(0, Math.min(progress, 100));
    }

    public int goalProgress(Collection<Measure> measures) {
        if (measures == null || measures.isEmpty()) {
            return 0;
        }
        long total = measures.stream().mapToLong(this::measureProgress).sum();
        return (int) (total / measures.size());
    }

    public int averageProgress(Collection<Integer> progresses) {
        if (progresses == null || progresses.isEmpty()) {
            return 0;
        }
        long total = progresses.stream().mapToLong(Integer::longValue).sum();
        return (int) (total / progresses.size());
    }

    public GoalState goalState(Goal goal, List<Measure> measures, LocalDate today) {
        boolean hasMeasures = measures != null && !measures.isEmpty();
        boolean allFinished = hasMeasures && measures.stream().allMatch(this::isFinished);
        boolean closed = Boolean.TRUE.equals(goal.getClosed());

        String status;
        String statusText;
        if (closed || allFinished) {
            status = "completed";
            statusText = "已完成";
        } else if (today.isAfter(goal.getEndDate())) {
            status = "overdue";
            statusText = "已逾期";
        } else if (!today.isBefore(goal.getStartDate()) && allCountsAreZero(measures)) {
            status = "not_started";
            statusText = "未开始";
        } else {
            status = "in_progress";
            statusText = "进行中";
        }

        int daysLeft = (int) ChronoUnit.DAYS.between(today, goal.getEndDate());
        return new GoalState(status, statusText, daysLeft);
    }

    public boolean isFinished(Measure measure) {
        return measure.getCompletedCount() != null
                && measure.getTargetCount() != null
                && measure.getCompletedCount() >= measure.getTargetCount();
    }

    private boolean allCountsAreZero(List<Measure> measures) {
        if (measures == null || measures.isEmpty()) {
            return true;
        }
        return measures.stream().allMatch(measure ->
                measure.getCompletedCount() == null || measure.getCompletedCount() == 0);
    }

    public record GoalState(String status, String statusText, int daysLeft) {
    }
}
