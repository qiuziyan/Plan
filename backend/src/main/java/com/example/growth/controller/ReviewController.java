package com.example.growth.controller;

import com.example.growth.dto.Requests;
import com.example.growth.dto.Responses;
import com.example.growth.service.ReviewService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/goals/{goalId}/reviews")
    public List<Responses.ReviewView> list(@PathVariable Long goalId) {
        return reviewService.list(goalId);
    }

    @PostMapping("/goals/{goalId}/reviews")
    public Responses.ReviewView create(
            @PathVariable Long goalId,
            @RequestBody Requests.ReviewInput input) {
        return reviewService.create(goalId, input);
    }

    @PutMapping("/reviews/{id}")
    public Responses.ReviewView update(
            @PathVariable Long id,
            @RequestBody Requests.ReviewInput input) {
        return reviewService.update(id, input);
    }

    @DeleteMapping("/reviews/{id}")
    public void delete(@PathVariable Long id) {
        reviewService.delete(id);
    }
}
