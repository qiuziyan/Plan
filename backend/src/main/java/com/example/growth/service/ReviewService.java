package com.example.growth.service;

import com.example.growth.common.ApiException;
import com.example.growth.dto.Requests;
import com.example.growth.dto.Responses;
import com.example.growth.entity.Review;
import com.example.growth.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final GoalService goalService;
    private final ViewAssembler assembler;

    public ReviewService(
            ReviewRepository reviewRepository,
            GoalService goalService,
            ViewAssembler assembler) {
        this.reviewRepository = reviewRepository;
        this.goalService = goalService;
        this.assembler = assembler;
    }

    @Transactional(readOnly = true)
    public List<Responses.ReviewView> list(Long goalId) {
        goalService.requireOwnedGoal(goalId);
        return reviewRepository.findByGoalIdForDisplay(goalId).stream()
                .map(assembler::reviewView)
                .toList();
    }

    @Transactional
    public Responses.ReviewView create(Long goalId, Requests.ReviewInput input) {
        goalService.requireOwnedGoal(goalId);
        Review review = new Review();
        review.setGoalId(goalId);
        review.setContent(validateContent(input.content()));
        review.setAdjustment(validateAdjustment(input.adjustment()));
        String status = validateStatus(input.status());
        validateDoneDate(status, input.reviewDate());
        review.setStatus(status);
        review.setReviewDate(input.reviewDate());
        reviewRepository.save(review);
        return assembler.reviewView(review);
    }

    @Transactional
    public Responses.ReviewView update(Long id, Requests.ReviewInput input) {
        Review review = requireOwnedReview(id);
        review.setContent(validateContent(input.content()));
        review.setAdjustment(validateAdjustment(input.adjustment()));
        review.setStatus(validateStatus(input.status()));
        review.setReviewDate(input.reviewDate());
        validateDoneDate(review.getStatus(), review.getReviewDate());
        reviewRepository.save(review);
        return assembler.reviewView(review);
    }

    @Transactional
    public void delete(Long id) {
        requireOwnedReview(id);
        reviewRepository.deleteById(id);
    }

    private Review requireOwnedReview(Long id) {
        Review review = reviewRepository.findById(id).orElseThrow(ApiException::notFound);
        goalService.requireOwnedGoal(review.getGoalId());
        return review;
    }

    private String validateContent(String value) {
        String content = value == null ? "" : value.trim();
        if (content.isEmpty()) {
            throw ApiException.badRequest("复盘详情必填");
        }
        if (content.length() > 2000) {
            throw ApiException.badRequest("复盘详情不能超过 2000 个字");
        }
        return content;
    }

    private String validateAdjustment(String value) {
        if (value == null) {
            return null;
        }
        String adjustment = value.trim();
        if (adjustment.length() > 1000) {
            throw ApiException.badRequest("调整举措不能超过 1000 个字");
        }
        return adjustment.isEmpty() ? null : adjustment;
    }

    private String validateStatus(String value) {
        String status = value == null || value.isBlank() ? "pending" : value.trim();
        if (!"pending".equals(status) && !"done".equals(status)) {
            throw ApiException.badRequest("复盘状态不正确");
        }
        return status;
    }

    private void validateDoneDate(String status, java.time.LocalDate reviewDate) {
        if ("done".equals(status) && reviewDate == null) {
            throw ApiException.badRequest("已完成复盘必须填写完成日期");
        }
    }
}
