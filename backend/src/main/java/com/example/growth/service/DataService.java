package com.example.growth.service;

import com.example.growth.common.ApiException;
import com.example.growth.dto.ExportDtos;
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

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DataService {

    private final DimensionRepository dimensionRepository;
    private final GoalRepository goalRepository;
    private final MeasureRepository measureRepository;
    private final ReviewRepository reviewRepository;
    private final CurrentUserService currentUserService;

    public DataService(
            DimensionRepository dimensionRepository,
            GoalRepository goalRepository,
            MeasureRepository measureRepository,
            ReviewRepository reviewRepository,
            CurrentUserService currentUserService) {
        this.dimensionRepository = dimensionRepository;
        this.goalRepository = goalRepository;
        this.measureRepository = measureRepository;
        this.reviewRepository = reviewRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public ExportDtos.ExportPayload exportAll() {
        Long ownerId = currentUserService.requireUserId();
        List<Dimension> dimensions = dimensionRepository.findByOwnerIdOrderBySortOrderAscIdAsc(ownerId);
        List<Long> dimensionIds = dimensions.stream().map(Dimension::getId).toList();
        List<Goal> goals = dimensionIds.isEmpty()
                ? List.of()
                : goalRepository.findByDimensionIdInOrderByDimensionIdAscIdDesc(dimensionIds);
        List<Long> goalIds = goals.stream().map(Goal::getId).toList();
        Map<Long, List<Measure>> measures = goalIds.isEmpty()
                ? Map.of()
                : measureRepository.findByGoalIdIn(goalIds).stream()
                .collect(Collectors.groupingBy(Measure::getGoalId));
        Map<Long, List<Review>> reviews = goalIds.isEmpty()
                ? Map.of()
                : reviewRepository.findByGoalIdIn(goalIds).stream()
                .collect(Collectors.groupingBy(Review::getGoalId));
        Map<Long, List<Goal>> goalsByDimension = goals.stream()
                .collect(Collectors.groupingBy(Goal::getDimensionId));

        List<ExportDtos.ExportDimension> exportedDimensions = dimensions.stream()
                .map(dimension -> new ExportDtos.ExportDimension(
                        dimension.getId(),
                        dimension.getName(),
                        dimension.getDescription(),
                        dimension.getColor(),
                        dimension.getSortOrder(),
                        dimension.getCreatedAt(),
                        dimension.getUpdatedAt(),
                        goalsByDimension.getOrDefault(dimension.getId(), List.of()).stream()
                                .map(goal -> exportGoal(goal, measures, reviews))
                                .toList()
                ))
                .toList();
        return new ExportDtos.ExportPayload(1, LocalDateTime.now(), exportedDimensions);
    }

    @Transactional
    public Map<String, Integer> importAll(ExportDtos.ExportPayload payload) {
        if (payload == null || payload.dimensions() == null) {
            throw ApiException.badRequest("导入文件缺少方向数据");
        }

        validatePayload(payload);
        Long ownerId = currentUserService.requireUserId();
        clearUserData(ownerId);

        int dimensionCount = 0;
        int goalCount = 0;
        int measureCount = 0;
        int reviewCount = 0;

        int dimensionSort = 0;
        for (ExportDtos.ExportDimension inputDimension : payload.dimensions()) {
            Dimension dimension = new Dimension();
            dimension.setOwnerId(ownerId);
            dimension.setName(inputDimension.name().trim());
            dimension.setDescription(trimToNull(inputDimension.description()));
            dimension.setColor(defaultColor(inputDimension.color()));
            dimension.setSortOrder(inputDimension.sortOrder() == null
                    ? dimensionSort
                    : inputDimension.sortOrder());
            dimension.setCreatedAt(inputDimension.createdAt());
            dimensionRepository.save(dimension);
            dimensionCount++;
            dimensionSort++;

            List<ExportDtos.ExportGoal> inputGoals =
                    inputDimension.goals() == null ? List.of() : inputDimension.goals();
            for (ExportDtos.ExportGoal inputGoal : inputGoals) {
                Goal goal = new Goal();
                goal.setDimensionId(dimension.getId());
                goal.setTitle(inputGoal.title().trim());
                goal.setDescription(trimToNull(inputGoal.description()));
                goal.setStartDate(inputGoal.startDate());
                goal.setEndDate(inputGoal.endDate());
                goal.setClosed(Boolean.TRUE.equals(inputGoal.closed()));
                goal.setCreatedAt(inputGoal.createdAt());
                goalRepository.save(goal);
                goalCount++;

                List<ExportDtos.ExportMeasure> inputMeasures =
                        inputGoal.measures() == null ? List.of() : inputGoal.measures();
                int measureSort = 0;
                for (ExportDtos.ExportMeasure inputMeasure : inputMeasures) {
                    Measure measure = new Measure();
                    measure.setGoalId(goal.getId());
                    measure.setContent(inputMeasure.content().trim());
                    measure.setUnit(defaultUnit(inputMeasure.unit()));
                    measure.setTargetCount(inputMeasure.targetCount() == null
                            ? 1
                            : inputMeasure.targetCount());
                    measure.setCompletedCount(inputMeasure.completedCount() == null
                            ? 0
                            : inputMeasure.completedCount());
                    measure.setSortOrder(inputMeasure.sortOrder() == null
                            ? measureSort
                            : inputMeasure.sortOrder());
                    measure.setCreatedAt(inputMeasure.createdAt());
                    measureRepository.save(measure);
                    measureCount++;
                    measureSort++;
                }

                List<ExportDtos.ExportReview> inputReviews =
                        inputGoal.reviews() == null ? List.of() : inputGoal.reviews();
                for (ExportDtos.ExportReview inputReview : inputReviews) {
                    Review review = new Review();
                    review.setGoalId(goal.getId());
                    review.setContent(inputReview.content().trim());
                    review.setAdjustment(trimToNull(inputReview.adjustment()));
                    review.setReviewDate(inputReview.reviewDate());
                    review.setStatus(inputReview.status());
                    review.setCreatedAt(inputReview.createdAt());
                    reviewRepository.save(review);
                    reviewCount++;
                }
            }
        }

        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("dimensions", dimensionCount);
        counts.put("goals", goalCount);
        counts.put("measures", measureCount);
        counts.put("reviews", reviewCount);
        return counts;
    }

    private void clearUserData(Long ownerId) {
        List<Long> dimensionIds = dimensionRepository.findIdsByOwnerId(ownerId);
        if (dimensionIds.isEmpty()) {
            return;
        }
        List<Long> goalIds = goalRepository.findIdsByDimensionIdIn(dimensionIds);
        if (!goalIds.isEmpty()) {
            measureRepository.deleteByGoalIdIn(goalIds);
            reviewRepository.deleteByGoalIdIn(goalIds);
        }
        goalRepository.deleteByDimensionIdIn(dimensionIds);
        dimensionRepository.deleteByIdIn(dimensionIds);
    }

    private void validatePayload(ExportDtos.ExportPayload payload) {
        Set<String> dimensionNames = new HashSet<>();
        for (ExportDtos.ExportDimension dimension : payload.dimensions()) {
            if (dimension == null) {
                throw ApiException.badRequest("导入文件包含无效方向");
            }
            String name = dimension.name() == null ? "" : dimension.name().trim();
            if (name.isEmpty() || name.length() > 30) {
                throw ApiException.badRequest("方向名称必填且不超过 30 个字");
            }
            if (!dimensionNames.add(name.toLowerCase(Locale.ROOT))) {
                throw ApiException.badRequest("已存在同名方向");
            }
            validateLength(dimension.description(), 200, "方向描述不能超过 200 个字");

            for (ExportDtos.ExportGoal goal :
                    dimension.goals() == null ? List.<ExportDtos.ExportGoal>of() : dimension.goals()) {
                if (goal == null || goal.title() == null || goal.title().trim().isEmpty()) {
                    throw ApiException.badRequest("目标名称必填");
                }
                validateLength(goal.title(), 80, "目标名称不能超过 80 个字");
                validateLength(goal.description(), 500, "目标说明不能超过 500 个字");
                if (goal.startDate() == null || goal.endDate() == null) {
                    throw ApiException.badRequest("开始日期和结束日期必填");
                }
                if (goal.endDate().isBefore(goal.startDate())) {
                    throw ApiException.badRequest("结束日期不能早于开始日期");
                }
                for (ExportDtos.ExportMeasure measure :
                        goal.measures() == null ? List.<ExportDtos.ExportMeasure>of() : goal.measures()) {
                    if (measure == null || measure.content() == null || measure.content().trim().isEmpty()) {
                        throw ApiException.badRequest("措施内容必填");
                    }
                    validateLength(measure.content(), 200, "措施内容不能超过 200 个字");
                    if (measure.targetCount() != null && measure.targetCount() < 1) {
                        throw ApiException.badRequest("目标次数至少为 1");
                    }
                    if (measure.completedCount() != null && measure.completedCount() < 0) {
                        throw ApiException.badRequest("已完成次数不能小于 0");
                    }
                }
                for (ExportDtos.ExportReview review :
                        goal.reviews() == null ? List.<ExportDtos.ExportReview>of() : goal.reviews()) {
                    if (review == null || review.content() == null || review.content().trim().isEmpty()) {
                        throw ApiException.badRequest("复盘详情必填");
                    }
                    validateLength(review.content(), 2000, "复盘详情不能超过 2000 个字");
                    validateLength(review.adjustment(), 1000, "调整举措不能超过 1000 个字");
                    String status = review.status() == null ? "pending" : review.status();
                    if (!"pending".equals(status) && !"done".equals(status)) {
                        throw ApiException.badRequest("复盘状态不正确");
                    }
                    if ("done".equals(status) && review.reviewDate() == null) {
                        throw ApiException.badRequest("已完成复盘必须填写完成日期");
                    }
                }
            }
        }
    }

    private ExportDtos.ExportGoal exportGoal(
            Goal goal,
            Map<Long, List<Measure>> measures,
            Map<Long, List<Review>> reviews) {
        return new ExportDtos.ExportGoal(
                goal.getId(),
                goal.getDimensionId(),
                goal.getTitle(),
                goal.getDescription(),
                goal.getStartDate(),
                goal.getEndDate(),
                goal.getClosed(),
                goal.getCreatedAt(),
                goal.getUpdatedAt(),
                measures.getOrDefault(goal.getId(), List.of()).stream()
                        .map(measure -> new ExportDtos.ExportMeasure(
                                measure.getId(),
                                measure.getGoalId(),
                                measure.getContent(),
                                measure.getUnit(),
                                measure.getTargetCount(),
                                measure.getCompletedCount(),
                                measure.getSortOrder(),
                                measure.getCreatedAt(),
                                measure.getUpdatedAt()
                        ))
                        .toList(),
                reviews.getOrDefault(goal.getId(), List.of()).stream()
                        .map(review -> new ExportDtos.ExportReview(
                                review.getId(),
                                review.getGoalId(),
                                review.getContent(),
                                review.getAdjustment(),
                                review.getReviewDate(),
                                review.getStatus(),
                                review.getCreatedAt(),
                                review.getUpdatedAt()
                        ))
                        .toList()
        );
    }

    private void validateLength(String value, int max, String message) {
        if (value != null && value.trim().length() > max) {
            throw ApiException.badRequest(message);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    private String defaultColor(String value) {
        return value == null || value.isBlank() ? "#2E6B5E" : value.trim();
    }

    private String defaultUnit(String value) {
        return value == null || value.isBlank() ? "次" : value.trim();
    }
}
