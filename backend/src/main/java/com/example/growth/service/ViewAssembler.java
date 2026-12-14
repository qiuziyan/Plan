package com.example.growth.service;

import com.example.growth.dto.Responses;
import com.example.growth.entity.Goal;
import com.example.growth.entity.Measure;
import com.example.growth.entity.Review;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class ViewAssembler {

    private final ProgressCalculator progressCalculator;

    public ViewAssembler(ProgressCalculator progressCalculator) {
        this.progressCalculator = progressCalculator;
    }

    public Responses.GoalView goalView(Goal goal, List<Measure> measures) {
        int progress = progressCalculator.goalProgress(measures);
        ProgressCalculator.GoalState state =
                progressCalculator.goalState(goal, measures, LocalDate.now());
        int achieved = (int) measures.stream()
                .filter(progressCalculator::isFinished)
                .count();
        return new Responses.GoalView(
                goal.getId(),
                goal.getDimensionId(),
                goal.getTitle(),
                goal.getDescription(),
                goal.getStartDate(),
                goal.getEndDate(),
                Boolean.TRUE.equals(goal.getClosed()),
                progress,
                state.status(),
                state.statusText(),
                state.daysLeft(),
                measures.size(),
                achieved
        );
    }

    public Responses.MeasureView measureView(Measure measure) {
        return new Responses.MeasureView(
                measure.getId(),
                measure.getGoalId(),
                measure.getContent(),
                measure.getUnit(),
                measure.getTargetCount(),
                measure.getCompletedCount(),
                measure.getSortOrder(),
                progressCalculator.measureProgress(measure),
                progressCalculator.isFinished(measure)
        );
    }

    public Responses.ReviewView reviewView(Review review) {
        String status = "done".equals(review.getStatus()) ? "done" : "pending";
        String statusText = "done".equals(status) ? "已完成" : "待完成";
        return new Responses.ReviewView(
                review.getId(),
                review.getGoalId(),
                review.getContent(),
                review.getAdjustment(),
                review.getReviewDate(),
                status,
                statusText
        );
    }

    public Responses.GoalDetail goalDetail(
            Goal goal,
            String dimensionName,
            List<Measure> measures,
            List<Review> reviews) {
        int progress = progressCalculator.goalProgress(measures);
        ProgressCalculator.GoalState state =
                progressCalculator.goalState(goal, measures, LocalDate.now());
        return new Responses.GoalDetail(
                goal.getId(),
                goal.getDimensionId(),
                dimensionName,
                goal.getTitle(),
                goal.getDescription(),
                goal.getStartDate(),
                goal.getEndDate(),
                Boolean.TRUE.equals(goal.getClosed()),
                progress,
                state.status(),
                state.statusText(),
                state.daysLeft(),
                measures.stream().map(this::measureView).toList(),
                reviews.stream().map(this::reviewView).toList()
        );
    }
}
