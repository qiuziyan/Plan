package com.example.growth.controller;

import com.example.growth.dto.ExportDtos;
import com.example.growth.service.DataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class DataController {

    private final DataService dataService;

    public DataController(DataService dataService) {
        this.dataService = dataService;
    }

    @GetMapping("/export")
    public ExportDtos.ExportPayload exportAll() {
        return dataService.exportAll();
    }

    @PostMapping("/import")
    public Map<String, Integer> importAll(@RequestBody ExportDtos.ExportPayload payload) {
        return dataService.importAll(payload);

    }
}
