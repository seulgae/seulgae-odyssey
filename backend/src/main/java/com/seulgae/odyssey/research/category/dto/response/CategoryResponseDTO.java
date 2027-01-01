package com.seulgae.odyssey.research.category.dto.response;

/* 카테고리 한 건과 삭제되지 않은 글 수 */
public record CategoryResponseDTO(String id, String label, long count) {
}
