package com.seulgae.odyssey.research.category.dto.response;

import java.util.List;

/* total 은 카테고리 없는 글까지 포함한 전체 글 수 */
public record CategoryListResponseDTO(long total, List<CategoryResponseDTO> items) {
}
