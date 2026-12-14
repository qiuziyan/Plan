package com.example.growth.service;

import com.example.growth.entity.Goal;
import com.example.growth.entity.Measure;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProgressCalculatorTest {

    private final ProgressCalculator calculator = new ProgressCalculator();

    @Test
    void calculatesMeasureAndGoalProgressWithRoundingDown() {
        Measure first = measure(2, 3);
        Measure second = measure(1, 3);

        assertThat(calculator.measureProgress(first)).isEqualTo(66);
        assertThat(calculator.goalProgress(List.of(first, second))).isEqualTo(49);
        assertThat(calculator.goalProgress(List.of())).isZero();
    }

    @Test
    void matchesGoalStatusOrder() {
        LocalDate today = LocalDate.of(2026, 12, 11);

        Goal unfinished = goal(today.minusDays(10), today.plusDays(10), false);
        assertThat(calculator.goalState(unfinished, List.of(measure(0, 3)), today).status())
                .isEqualTo("not_started");

        Goal overdue = goal(today.minusDays(10), today.minusDays(1), false);
        assertThat(calculator.goalState(overdue, List.of(measure(1, 3)), today).status())
                .isEqualTo("overdue");

        Goal completed = goal(today.minusDays(10), today.plusDays(10), false);
        assertThat(calculator.goalState(completed, List.of(measure(3, 3)), today).status())
                .isEqualTo("completed");

        Goal closed = goal(today.minusDays(10), today.minusDays(1), true);
        assertThat(calculator.goalState(closed, List.of(measure(0, 3)), today).status())
                .isEqualTo("completed");
    }

    private Measure measure(int completed, int target) {
        Measure measure = new Measure();
        measure.setCompletedCount(completed);
        measure.setTargetCount(target);
        return measure;
    }

    private Goal goal(LocalDate start, LocalDate end, boolean closed) {
        Goal goal = new Goal();
        goal.setStartDate(start);
        goal.setEndDate(end);
        goal.setClosed(closed);
        return goal;
    }
}
