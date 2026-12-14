package com.example.growth.service;

import com.example.growth.common.ApiException;
import com.example.growth.dto.Requests;
import com.example.growth.dto.Responses;
import com.example.growth.entity.Goal;
import com.example.growth.entity.Measure;
import com.example.growth.repository.GoalRepository;
import com.example.growth.repository.MeasureRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class MeasureService {

    private final MeasureRepository measureRepository;
    private final GoalRepository goalRepository;
    private final GoalService goalService;
    private final ViewAssembler assembler;
    private final ProgressCalculator progressCalculator;

    public MeasureService(
            MeasureRepository measureRepository,
            GoalRepository goalRepository,
            GoalService goalService,
            ViewAssembler assembler,
            ProgressCalculator progressCalculator) {
        this.measureRepository = measureRepository;
        this.goalRepository = goalRepository;
        this.goalService = goalService;
        this.assembler = assembler;
        this.progressCalculator = progressCalculator;
    }

    @Transactional
    public Responses.MeasureView create(Long goalId, Requests.MeasureInput input) {
        goalService.requireOwnedGoal(goalId);
        Measure measure = new Measure();
        measure.setGoalId(goalId);
        measure.setContent(validateContent(input.content()));
        measure.setUnit(validateUnit(input.unit()));
        measure.setTargetCount(validateTarget(input.targetCount()));
        measure.setCompletedCount(0);
        measure.setSortOrder(measureRepository.findMaxSortOrder(goalId) + 1);
        measureRepository.save(measure);
        return assembler.measureView(measure);
    }

    @Transactional
    public Responses.MeasureView update(Long id, Requests.MeasureInput input) {
        Measure measure = requireOwnedMeasure(id);
        if (input.content() != null) {
            measure.setContent(validateContent(input.content()));
        }
        if (input.unit() != null) {
            measure.setUnit(validateUnit(input.unit()));
        }
        if (input.targetCount() != null) {
            measure.setTargetCount(validateTarget(input.targetCount()));
        }
        if (input.completedCount() != null) {
            if (input.completedCount() < 0) {
                throw ApiException.badRequest("已完成次数不能小于 0");
            }
            measure.setCompletedCount(input.completedCount());
        }
        measureRepository.save(measure);
        return assembler.measureView(measure);
    }

    @Transactional
    public void delete(Long id) {
        requireOwnedMeasure(id);
        measureRepository.deleteById(id);
    }

    @Transactional
    public Responses.MeasureMutationView increment(Long id) {
        Measure measure = requireOwnedMeasure(id);
        int current = measure.getCompletedCount();
        measure.setCompletedCount(Math.min(current + 1, measure.getTargetCount()));
        measureRepository.save(measure);
        return mutationView(measure);
    }

    @Transactional
    public Responses.MeasureMutationView decrement(Long id) {
        Measure measure = requireOwnedMeasure(id);
        measure.setCompletedCount(Math.max(measure.getCompletedCount() - 1, 0));
        measureRepository.save(measure);
        return mutationView(measure);
    }

    @Transactional
    public void reorder(Long goalId, Requests.ReorderInput input) {
        goalService.requireOwnedGoal(goalId);
        List<Measure> existing = measureRepository.findByGoalIdOrderBySortOrderAscIdAsc(goalId);
        List<Long> ids = input == null ? null : input.ids();
        if (ids == null) {
            throw ApiException.badRequest("措施排序数据不完整");
        }
        Set<Long> existingIds = new HashSet<>(existing.stream().map(Measure::getId).toList());
        Set<Long> requestedIds = new HashSet<>(ids);
        if (ids.size() != existing.size()
                || requestedIds.size() != ids.size()
                || !existingIds.equals(requestedIds)) {
            throw ApiException.badRequest("措施排序数据不完整");
        }
        for (int index = 0; index < ids.size(); index++) {
            measureRepository.updateSortOrder(ids.get(index), goalId, index);
        }
    }

    private Measure requireOwnedMeasure(Long id) {
        Measure measure = measureRepository.findById(id).orElseThrow(ApiException::notFound);
        goalService.requireOwnedGoal(measure.getGoalId());
        return measure;
    }

    private Responses.MeasureMutationView mutationView(Measure measure) {
        Goal goal = goalRepository.findById(measure.getGoalId()).orElseThrow(ApiException::notFound);
        List<Measure> measures = measureRepository.findByGoalIdOrderBySortOrderAscIdAsc(goal.getId());
        int progress = progressCalculator.goalProgress(measures);
        ProgressCalculator.GoalState state =
                progressCalculator.goalState(goal, measures, LocalDate.now());
        return new Responses.MeasureMutationView(
                assembler.measureView(measure),
                progress,
                state.status(),
                state.statusText()
        );
    }

    private String validateContent(String value) {
        String content = value == null ? "" : value.trim();
        if (content.isEmpty()) {
            throw ApiException.badRequest("措施内容必填");
        }
        if (content.length() > 200) {
            throw ApiException.badRequest("措施内容不能超过 200 个字");
        }
        return content;
    }

    private String validateUnit(String value) {
        String unit = value == null || value.isBlank() ? "次" : value.trim();
        if (unit.length() > 10) {
            throw ApiException.badRequest("单位不能超过 10 个字");
        }
        return unit;
    }

    private int validateTarget(Integer value) {
        int target = value == null ? 1 : value;
        if (target < 1) {
            throw ApiException.badRequest("目标次数至少为 1");
        }
        return target;
    }
}
