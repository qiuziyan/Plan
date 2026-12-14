package com.example.growth.service;

import com.example.growth.common.ApiException;
import com.example.growth.dto.Requests;
import com.example.growth.dto.Responses;
import com.example.growth.entity.Dimension;
import com.example.growth.entity.Goal;
import com.example.growth.entity.Measure;
import com.example.growth.entity.Review;
import com.example.growth.repository.DimensionRepository;
import com.example.growth.repository.GoalRepository;
import com.example.growth.repository.MeasureRepository;
import com.example.growth.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final DimensionRepository dimensionRepository;
    private final MeasureRepository measureRepository;
    private final ReviewRepository reviewRepository;
    private final DimensionService dimensionService;
    private final ViewAssembler assembler;

    public GoalService(
            GoalRepository goalRepository,
            DimensionRepository dimensionRepository,
            MeasureRepository measureRepository,
            ReviewRepository reviewRepository,
            DimensionService dimensionService,
            ViewAssembler assembler) {
        this.goalRepository = goalRepository;
        this.dimensionRepository = dimensionRepository;
        this.measureRepository = measureRepository;
        this.reviewRepository = reviewRepository;
        this.dimensionService = dimensionService;
        this.assembler = assembler;
    }

    @Transactional(readOnly = true)
    public List<Responses.GoalView> listByDimension(Long dimensionId) {
        dimensionService.requireOwnedDimension(dimensionId);
        List<Goal> goals = goalRepository.findByDimensionIdOrderByIdDesc(dimensionId);
        if (goals.isEmpty()) {
            return List.of();
        }
        List<Long> goalIds = goals.stream().map(Goal::getId).toList();
        Map<Long, List<Measure>> grouped = measureRepository.findByGoalIdIn(goalIds).stream()
                .collect(Collectors.groupingBy(Measure::getGoalId));
        return goals.stream()
                .map(goal -> assembler.goalView(goal, grouped.getOrDefault(goal.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Responses.GoalDetail get(Long id) {
        Goal goal = requireOwnedGoal(id);
        Dimension dimension = dimensionRepository.findById(goal.getDimensionId()).orElse(null);
        List<Measure> measures = measureRepository.findByGoalIdOrderBySortOrderAscIdAsc(id);
        List<Review> reviews = reviewRepository.findByGoalIdForDisplay(id);
        String dimensionName = dimension == null ? "未知方向" : dimension.getName();
        return assembler.goalDetail(goal, dimensionName, measures, reviews);
    }

    @Transactional
    public Responses.GoalView create(Requests.GoalInput input) {
        if (input.dimensionId() == null) {
            throw ApiException.notFound();
        }
        dimensionService.requireOwnedDimension(input.dimensionId());

        Goal goal = new Goal();
        goal.setDimensionId(input.dimensionId());
        goal.setTitle(validateTitle(input.title()));
        goal.setDescription(cleanDescription(input.description()));
        applyDates(goal, input.startDate(), input.endDate());
        goal.setClosed(false);
        goalRepository.save(goal);
        return assembler.goalView(goal, List.of());
    }

    @Transactional
    public Responses.GoalView update(Long id, Requests.GoalInput input) {
        Goal goal = requireOwnedGoal(id);
        if (input.title() != null) {
            goal.setTitle(validateTitle(input.title()));
        }
        if (input.description() != null) {
            goal.setDescription(cleanDescription(input.description()));
        }
        if (input.startDate() != null || input.endDate() != null) {
            applyDates(
                    goal,
                    input.startDate() == null ? goal.getStartDate() : input.startDate(),
                    input.endDate() == null ? goal.getEndDate() : input.endDate()
            );
        }
        if (input.closed() != null) {
            goal.setClosed(input.closed());
        }
        goalRepository.save(goal);
        List<Measure> measures = measureRepository.findByGoalIdOrderBySortOrderAscIdAsc(id);
        return assembler.goalView(goal, measures);
    }

    @Transactional
    public Map<String, Integer> delete(Long id) {
        requireOwnedGoal(id);
        int deletedMeasures = measureRepository.deleteByGoalId(id);
        int deletedReviews = reviewRepository.deleteByGoalId(id);
        goalRepository.deleteById(id);

        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("deletedMeasures", deletedMeasures);
        result.put("deletedReviews", deletedReviews);
        return result;
    }

    public Goal requireOwnedGoal(Long id) {
        Goal goal = goalRepository.findById(id).orElseThrow(ApiException::notFound);
        dimensionService.requireOwnedDimension(goal.getDimensionId());
        return goal;
    }

    private String validateTitle(String value) {
        String title = value == null ? "" : value.trim();
        if (title.isEmpty()) {
            throw ApiException.badRequest("目标名称必填");
        }
        if (title.length() > 80) {
            throw ApiException.badRequest("目标名称不能超过 80 个字");
        }
        return title;
    }

    private String cleanDescription(String value) {
        if (value == null) {
            return null;
        }
        String description = value.trim();
        if (description.length() > 500) {
            throw ApiException.badRequest("目标说明不能超过 500 个字");
        }
        return description.isEmpty() ? null : description;
    }

    private void applyDates(Goal goal, java.time.LocalDate startDate, java.time.LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw ApiException.badRequest("开始日期和结束日期必填");
        }
        if (endDate.isBefore(startDate)) {
            throw ApiException.badRequest("结束日期不能早于开始日期");
        }
        goal.setStartDate(startDate);
        goal.setEndDate(endDate);
    }
}
