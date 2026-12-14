package com.example.growth.config;

import com.example.growth.repository.DimensionRepository;
import com.example.growth.repository.GoalRepository;
import com.example.growth.repository.MeasureRepository;
import com.example.growth.repository.ReviewRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LegacyDataCleaner implements ApplicationRunner {

    private final DimensionRepository dimensionRepository;
    private final GoalRepository goalRepository;
    private final MeasureRepository measureRepository;
    private final ReviewRepository reviewRepository;

    public LegacyDataCleaner(
            DimensionRepository dimensionRepository,
            GoalRepository goalRepository,
            MeasureRepository measureRepository,
            ReviewRepository reviewRepository) {
        this.dimensionRepository = dimensionRepository;
        this.goalRepository = goalRepository;
        this.measureRepository = measureRepository;
        this.reviewRepository = reviewRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!dimensionRepository.existsByOwnerIdIsNull()) {
            return;
        }
        measureRepository.deleteAllBulk();
        reviewRepository.deleteAllBulk();
        goalRepository.deleteAllBulk();
        dimensionRepository.deleteAllBulk();
    }
}
