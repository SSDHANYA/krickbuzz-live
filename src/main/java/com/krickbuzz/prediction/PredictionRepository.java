package com.krickbuzz.prediction;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    boolean existsByUserIdAndCycleAndInningsAndOverNo(Long userId, int cycle, int innings, int overNo);
    List<Prediction> findByCycleAndInningsAndOverNo(int cycle, int innings, int overNo);
}