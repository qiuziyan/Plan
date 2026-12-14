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

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class DimensionService {

    private static final String DEFAULT_COLOR = "#2E6B5E";

    private final DimensionRepository dimensionRepository;
    private final GoalRepository goalRepository;
    private final MeasureRepository measureRepository;
    private final ReviewRepository reviewRepository;
    private final ViewAssembler assembler;
    private final ProgressCalculator progressCalculator;
    private final CurrentUserService currentUserService;

    public DimensionService(
            DimensionRepository dimensionRepository,
            GoalRepository goalRepository,
            MeasureRepository measureRepository,
            ReviewRepository reviewRepository,
            ViewAssembler assembler,
            ProgressCalculator progressCalculator,
            CurrentUserService currentUserService) {
        this.dimensionRepository = dimensionRepository;
        this.goalRepository = goalRepository;
        this.measureRepository = measureRepository;
        this.reviewRepository = reviewRepository;
        this.assembler = assembler;
        this.progressCalculator = progressCalculator;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<Responses.DimensionView> list() {
        Long ownerId = currentUserService.requireUserId();
        List<Dimension> dimensions = dimensionRepository.findByOwnerIdOrderBySortOrderAscIdAsc(ownerId);
        return buildViews(dimensions);
    }

    @Transactional(readOnly = true)
    public Responses.DimensionView get(Long id) {
        Dimension dimension = requireOwnedDimension(id);
        return buildViews(List.of(dimension)).get(0);
    }

    @Transactional
    public Responses.DimensionView create(Requests.DimensionInput input) {
        Long ownerId = currentUserService.requireUserId();
        String name = validateName(input.name());
        ensureUniqueName(name, ownerId, null);

        Dimension dimension = new Dimension();
        dimension.setOwnerId(ownerId);
        dimension.setName(name);
        dimension.setDescription(cleanNullable(input.description(), 200, "方向描述不能超过 200 个字"));
        dimension.setColor(cleanColor(input.color()));
        dimension.setSortOrder(dimensionRepository.findMaxSortOrder(ownerId) + 1);
        dimensionRepository.save(dimension);
        return buildViews(List.of(dimension)).get(0);
    }

    @Transactional
    public Responses.DimensionView update(Long id, Requests.DimensionInput input) {
        Dimension dimension = requireOwnedDimension(id);
        String name = validateName(input.name());
        ensureUniqueName(name, dimension.getOwnerId(), id);

        dimension.setName(name);
        dimension.setDescription(cleanNullable(input.description(), 200, "方向描述不能超过 200 个字"));
        dimension.setColor(cleanColor(input.color()));
        dimensionRepository.save(dimension);
        return buildViews(List.of(dimension)).get(0);
    }

    @Transactional
    public Map<String, Integer> delete(Long id) {
        Dimension dimension = requireOwnedDimension(id);
        List<Long> goalIds = goalRepository.findIdsByDimensionId(dimension.getId());

        int deletedMeasures = 0;
        int deletedReviews = 0;
        if (!goalIds.isEmpty()) {
            deletedMeasures = measureRepository.deleteByGoalIdIn(goalIds);
            deletedReviews = reviewRepository.deleteByGoalIdIn(goalIds);
        }
        int deletedGoals = goalRepository.deleteByDimensionId(dimension.getId());
        dimensionRepository.deleteById(dimension.getId());

        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("deletedGoals", deletedGoals);
        result.put("deletedMeasures", deletedMeasures);
        result.put("deletedReviews", deletedReviews);
        return result;
    }

    public Dimension requireOwnedDimension(Long id) {
        Long ownerId = currentUserService.requireUserId();
        return dimensionRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(ApiException::notFound);
    }

    private List<Responses.DimensionView> buildViews(List<Dimension> dimensions) {
        if (dimensions.isEmpty()) {
            return List.of();
        }

        List<Long> dimensionIds = dimensions.stream().map(Dimension::getId).toList();
        Map<Long, List<Goal>> goalsByDimension = goalRepository
                .findByDimensionIdInOrderByDimensionIdAscIdDesc(dimensionIds)
                .stream()
                .collect(Collectors.groupingBy(
                        Goal::getDimensionId,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<Long> goalIds = goalsByDimension.values().stream()
                .flatMap(Collection::stream)
                .map(Goal::getId)
                .toList();

        Map<Long, List<Measure>> measuresByGoal = goalIds.isEmpty()
                ? Map.of()
                : measureRepository.findByGoalIdIn(goalIds).stream()
                .collect(Collectors.groupingBy(Measure::getGoalId));

        Map<Long, List<Review>> reviewsByGoal = goalIds.isEmpty()
                ? Map.of()
                : reviewRepository.findByGoalIdIn(goalIds).stream()
                .collect(Collectors.groupingBy(Review::getGoalId));

        return dimensions.stream().map(dimension -> {
            List<Goal> goals = goalsByDimension.getOrDefault(dimension.getId(), List.of());
            List<Integer> progresses = goals.stream()
                    .map(goal -> progressCalculator.goalProgress(
                            measuresByGoal.getOrDefault(goal.getId(), List.of())))
                    .toList();
            int activeGoalCount = (int) goals.stream()
                    .filter(goal -> !"completed".equals(assembler.goalView(
                            goal,
                            measuresByGoal.getOrDefault(goal.getId(), List.of())
                    ).status()))
                    .count();
            LocalDate lastReviewDate = goals.stream()
                    .flatMap(goal -> reviewsByGoal.getOrDefault(goal.getId(), List.of()).stream())
                    .map(Review::getReviewDate)
                    .filter(Objects::nonNull)
                    .max(Comparator.naturalOrder())
                    .orElse(null);

            return new Responses.DimensionView(
                    dimension.getId(),
                    dimension.getName(),
                    dimension.getDescription(),
                    dimension.getColor(),
                    goals.size(),
                    activeGoalCount,
                    progressCalculator.averageProgress(progresses),
                    lastReviewDate
            );
        }).toList();
    }

    private String validateName(String value) {
        String name = value == null ? "" : value.trim();
        if (name.isEmpty() || name.length() > 30) {
            throw ApiException.badRequest("方向名称必填且不超过 30 个字");
        }
        return name;
    }

    private void ensureUniqueName(String name, Long ownerId, Long id) {
        boolean exists = id == null
                ? dimensionRepository.existsByNameIgnoreCaseAndOwnerId(name, ownerId)
                : dimensionRepository.existsByNameIgnoreCaseAndOwnerIdAndIdNot(name, ownerId, id);
        if (exists) {
            throw ApiException.badRequest("已存在同名方向");
        }
    }

    private String cleanNullable(String value, int maxLength, String message) {
        if (value == null) {
            return null;
        }
        String cleaned = value.trim();
        if (cleaned.length() > maxLength) {
            throw ApiException.badRequest(message);
        }
        return cleaned.isEmpty() ? null : cleaned;
    }

    private String cleanColor(String value) {
        if (value == null || value.isBlank()) {
            return DEFAULT_COLOR;
        }
        String color = value.trim();
        if (color.length() > 16) {
            throw ApiException.badRequest("方向颜色格式不正确");
        }
        return color;
    }
}
