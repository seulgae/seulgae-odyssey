package com.seulgae.odyssey.ingest.dto;

/** 기존 항목 수정 시 바뀌는 값 하나 (before → after) */
public record ImportChangeDTO(String field, String before, String after) {
}
