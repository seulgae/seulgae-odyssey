package com.seulgae.odyssey.ingest.dto;

/** 붙여넣기 JSON 의 studies[] 한 항목. null 인 값은 "언급 없음" 으로 보고 기존 값을 유지한다. */
public record StudyImportItemDTO(String title, String category, String unit, Integer totalAmount,
                                 Integer currentAmount, String startDate, String targetDate, String memo) {
}
