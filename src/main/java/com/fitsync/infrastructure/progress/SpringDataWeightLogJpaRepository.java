package com.fitsync.infrastructure.progress;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataWeightLogJpaRepository extends JpaRepository<WeightLogJpaEntity, UUID> {

    List<WeightLogJpaEntity> findByUserIdOrderByLogDateAsc(UUID userId);
}
