package com.seulgae.odyssey.research.category.service;

import com.seulgae.odyssey.research.category.dto.response.CategoryListResponseDTO;
import java.util.Optional;

/**
 * 카테고리 목록 조회와 글 저장 시 카테고리 결정 기능을 정의한다.
 *
 * @author seulgae
 * @version 1.1, 이름으로 찾거나 만들기 추가
 * @see "None"
 */
public interface CategoryService {

    /**
     * 카테고리 목록과 그 정리 상태 글의 카테고리별 개수, 전체 개수를 반환한다.
     *
     * @param status 정리 상태(draft, done)
     * @return 카테고리 목록
     */
    CategoryListResponseDTO categories(String status);

    /* 이름이 있으면 같은 이름(대소문자 무시)을 찾거나 새로 만들고, 없으면 categoryId 를 확인한다. 둘 다 비면 카테고리 없음. */
    String resolve(String categoryId, String categoryName);

    Optional<String> labelOf(String categoryId);

}
