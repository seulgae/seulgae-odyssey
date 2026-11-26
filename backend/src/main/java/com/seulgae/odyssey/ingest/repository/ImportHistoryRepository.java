package com.seulgae.odyssey.ingest.repository;

import com.seulgae.odyssey.ingest.entity.ImportHistory;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 붙여넣기 이력 저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see com.seulgae.odyssey.ingest.entity.ImportHistory
 */
public interface ImportHistoryRepository extends JpaRepository<ImportHistory, Long> {
}
