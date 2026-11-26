package com.seulgae.odyssey.ingest.dto;

import java.util.List;
import java.util.Map;

/**
 * 미리보기 한 줄 (정형화된 결과).
 * - type: TODO / STUDY / JOB_APPLICATION  (어느 테이블에 들어가는지)
 * - action: CREATE(새로 추가) / UPDATE(기존 항목 수정) / UNCHANGED(바뀌는 값 없음)
 * - fields: 저장될 최종 값 (화면 표시용, 키는 엔티티 필드 이름)
 * - changes: UPDATE 일 때 바뀌는 값 목록
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see ImportPreviewDTO
 */
public record ImportRowDTO(String type, String action, String label, Map<String, String> fields,
                           List<ImportChangeDTO> changes) {
}
