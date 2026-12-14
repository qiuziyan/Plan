package com.example.growth.controller;

import com.example.growth.dto.Requests;
import com.example.growth.dto.Responses;
import com.example.growth.service.GoalService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping("/dimensions/{dimensionId}/goals")
    public List<Responses.GoalView> listByDimension(@PathVariable Long dimensionId) {
        return goalService.listByDimension(dimensionId);
    }

    @GetMapping("/goals/{id}")
    public Responses.GoalDetail get(@PathVariable Long id) {
        return goalService.get(id);
    }

    @PostMapping("/goals")
    public Responses.GoalView create(@RequestBody Requests.GoalInput input) {
        return goalService.create(input);
    }

    @PutMapping("/goals/{id}")
    public Responses.GoalView update(
            @PathVariable Long id,
            @RequestBody Requests.GoalInput input) {
        return goalService.update(id, input);
    }

    @DeleteMapping("/goals/{id}")
    public Map<String, Integer> delete(@PathVariable Long id) {
        return goalService.delete(id);
    }
}
