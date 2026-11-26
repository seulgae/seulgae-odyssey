package com.seulgae.odyssey.ingest.repository;

import com.seulgae.odyssey.ingest.entity.ImportHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportHistoryRepository extends JpaRepository<ImportHistory, Long> {
}
