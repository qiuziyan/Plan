package com.example.growth.controller;

import com.example.growth.dto.Requests;
import com.example.growth.dto.Responses;
import com.example.growth.service.DimensionService;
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
@RequestMapping("/api/dimensions")
public class DimensionController {

    private final DimensionService dimensionService;

    public DimensionController(DimensionService dimensionService) {
        this.dimensionService = dimensionService;
    }

    @GetMapping
    public List<Responses.DimensionView> list() {
        return dimensionService.list();
    }

    @GetMapping("/{id}")
    public Responses.DimensionView get(@PathVariable Long id) {
        return dimensionService.get(id);
    }

    @PostMapping
    public Responses.DimensionView create(@RequestBody Requests.DimensionInput input) {
        return dimensionService.create(input);
    }

    @PutMapping("/{id}")
    public Responses.DimensionView update(
            @PathVariable Long id,
            @RequestBody Requests.DimensionInput input) {
        return dimensionService.update(id, input);
    }

    @DeleteMapping("/{id}")
    public Map<String, Integer> delete(@PathVariable Long id) {
        return dimensionService.delete(id);
    }
}
