package com.seulgae.odyssey.ingest.dto;

import java.util.List;

/**
 * 저장 전 미리보기. errors 가 하나라도 있으면 저장할 수 없다. (전부 저장 또는 전부 취소)
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see ImportRowDTO
 */
public record ImportPreviewDTO(List<ImportRowDTO> rows, List<String> errors, int createCount, int updateCount) {

    /**
     * 저장할 수 있는 상태인지 확인한다.
     *
     * @return 오류가 없고 신규·수정이 1건 이상이면 true
     */
    public boolean applicable() {
        return errors.isEmpty() && createCount + updateCount > 0;
    }
}
