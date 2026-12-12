package com.repoguard.scan;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ToolRunRepository extends JpaRepository<ToolRunEntity, UUID> {

    List<ToolRunEntity> findByScanId(UUID scanId);
}
