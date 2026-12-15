package com.seulgae.odyssey.ingest.dto;

import java.util.List;

/**
 * AI 가 만들어 준 JSON 의 최상위 형식. {"version": 1, "todos": [...]}
 * 값 검증·코드 변환은 서비스에서 하므로 여기서는 문자열 그대로 받는다. (오류 메시지를 친절하게 만들기 위해)
 *
 * @author seulgae
 * @version 1.2, 할 일만 남김
 * @see com.seulgae.odyssey.ingest.service.impl.ImportPayloadParser
 */
public record ImportPayloadDTO(Integer version, List<TodoImportItemDTO> todos) {

    /**
     * todos 가 없으면 빈 목록으로 본다.
     *
     * @return 할 일 항목 목록
     */
    public List<TodoImportItemDTO> todosOrEmpty() {
        return todos == null ? List.of() : todos;
    }

    /**
     * 전체 항목 수.
     *
     * @return 항목 수
     */
    public int size() {
        return todosOrEmpty().size();
    }
}
