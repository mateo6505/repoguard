package com.repoguard.scan;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FindingRepository extends JpaRepository<FindingEntity, UUID> {

    List<FindingEntity> findByScanId(UUID scanId);
}
