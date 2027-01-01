package com.seulgae.odyssey.research.category.controller;

import com.seulgae.odyssey.research.category.dto.response.CategoryListResponseDTO;
import com.seulgae.odyssey.research.category.service.CategoryService;
import com.seulgae.odyssey.research.ResearchApiException;
import com.seulgae.odyssey.research.post.repository.Post;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RestController;

/**
 * 카테고리 트리와 글 수를 JSON으로 제공하는 REST 컨트롤러이다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see CategoryService
 */
@RestController
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * 카테고리 서비스를 주입받는다.
     *
     * @param categoryService 카테고리 서비스
     */
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * 카테고리 목록과 그 정리 상태 글의 카테고리별 개수, 전체 개수를 반환한다.
     *
     * @param status 정리 상태(draft, done, unused, 생략하면 done)
     * @return 카테고리 목록
     */
    @GetMapping("/api/v1/research/lab/categories")
    public CategoryListResponseDTO categories(@RequestParam(defaultValue = Post.STATUS_DONE) String status) {
        if (!Post.ALL_STATUSES.equals(status) && !Post.isStatus(status)) {
            throw ResearchApiException.badRequest(Post.STATUS_ERROR);
        }
        return categoryService.categories(status);
    }
}
