package com.example.growth.controller;

import com.example.growth.dto.Requests;
import com.example.growth.dto.Responses;
import com.example.growth.service.MeasureService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MeasureController {

    private final MeasureService measureService;

    public MeasureController(MeasureService measureService) {
        this.measureService = measureService;
    }

    @PostMapping("/goals/{goalId}/measures")
    public Responses.MeasureView create(
            @PathVariable Long goalId,
            @RequestBody Requests.MeasureInput input) {
        return measureService.create(goalId, input);
    }

    @PutMapping("/measures/{id}")
    public Responses.MeasureView update(
            @PathVariable Long id,
            @RequestBody Requests.MeasureInput input) {
        return measureService.update(id, input);
    }

    @DeleteMapping("/measures/{id}")
    public void delete(@PathVariable Long id) {
        measureService.delete(id);
    }

    @PostMapping("/measures/{id}/increment")
    public Responses.MeasureMutationView increment(@PathVariable Long id) {
        return measureService.increment(id);
    }

    @PostMapping("/measures/{id}/decrement")
    public Responses.MeasureMutationView decrement(@PathVariable Long id) {
        return measureService.decrement(id);
    }

    @PutMapping("/goals/{goalId}/measures/reorder")
    public void reorder(
            @PathVariable Long goalId,
            @RequestBody Requests.ReorderInput input) {
        measureService.reorder(goalId, input);
    }
}
