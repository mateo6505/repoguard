package com.repoguard.scan;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScanRepository extends JpaRepository<ScanEntity, UUID> {

    List<ScanEntity> findAllByOrderByCreatedAtDesc();

    List<ScanEntity> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
