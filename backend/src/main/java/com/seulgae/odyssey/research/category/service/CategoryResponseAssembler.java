package com.seulgae.odyssey.research.category.service;

import com.seulgae.odyssey.research.category.dto.response.CategoryListResponseDTO;
import com.seulgae.odyssey.research.category.dto.response.CategoryResponseDTO;
import com.seulgae.odyssey.research.category.repository.Category;
import java.util.List;
import java.util.Map;

/**
 * 카테고리 엔티티를 HTTP 응답 DTO로 조립한다.
 *
 * @author seulgae
 * @version 1.1, 그룹 트리를 평평한 목록으로
 * @see CategoryResponseDTO
 */
public final class CategoryResponseAssembler {

    private CategoryResponseAssembler() {
    }

    public static CategoryListResponseDTO toList(List<Category> categories, Map<String, Long> counts, long total) {
        List<CategoryResponseDTO> items = categories.stream()
                .map(c -> new CategoryResponseDTO(c.getId(), c.getLabel(), counts.getOrDefault(c.getId(), 0L)))
                .toList();
        return new CategoryListResponseDTO(total, items);
    }
}
