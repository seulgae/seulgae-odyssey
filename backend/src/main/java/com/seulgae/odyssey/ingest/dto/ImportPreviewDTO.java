package com.seulgae.odyssey.ingest.dto;

import java.util.List;

/**
 * 저장 전 미리보기. errors 가 하나라도 있으면 저장할 수 없다. (전부 저장 또는 전부 취소)
 */
public record ImportPreviewDTO(List<ImportRowDTO> rows, List<String> errors, int createCount, int updateCount) {

    public boolean applicable() {
        return errors.isEmpty() && createCount + updateCount > 0;
    }
}
