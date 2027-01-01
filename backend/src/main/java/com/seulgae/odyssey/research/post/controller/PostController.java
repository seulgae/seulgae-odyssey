package com.seulgae.odyssey.research.post.controller;

import com.seulgae.odyssey.research.post.dto.request.PostListRequestDTO;
import com.seulgae.odyssey.research.ResearchApiException;
import com.seulgae.odyssey.research.post.dto.request.PostRequestDTO;
import com.seulgae.odyssey.research.post.dto.request.PostStatusRequestDTO;
import com.seulgae.odyssey.research.post.dto.response.PostDetailResponseDTO;
import com.seulgae.odyssey.research.post.dto.response.PostPageResponseDTO;
import com.seulgae.odyssey.research.post.repository.Post;
import com.seulgae.odyssey.research.post.service.PostService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RestController;

/**
 * 연구소에 연결된 회원의 글 조회·작성·수정·삭제 API를 제공한다.
 *
 * @author seulgae
 * @version 1.3, 오디세이 회원 연결
 * @see PostService
 */
@RestController
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
@RequestMapping("/api/v1/research/lab/posts")
public class PostController {

    private final PostService postService;

    /**
     * 글 서비스를 주입받는다.
     *
     * @param postService 글 서비스
     */
    public PostController(PostService postService) {
        this.postService = postService;
    }

    /**
     * 조건에 맞는 글 목록을 반환한다.
     *
     * @param request 카테고리·태그·검색어·페이지 조건
     * @return 글 목록 페이지
     */
    @GetMapping
    public PostPageResponseDTO list(@ModelAttribute PostListRequestDTO request) {
        if (!Post.ALL_STATUSES.equals(request.status()) && !Post.isStatus(request.status())) {
            throw ResearchApiException.badRequest(Post.STATUS_ERROR);
        }
        return postService.list(request);
    }

    /**
     * 글 상세를 반환한다.
     *
     * @param slug 글 주소
     * @return 글 상세
     */
    @GetMapping("/{slug}")
    public PostDetailResponseDTO get(@PathVariable String slug) {
        return postService.get(slug);
    }

    /**
     * 새 글을 작성한다.
     *
     * @param request 글 내용
     * @return 작성한 글 상세
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostDetailResponseDTO create(@Valid @RequestBody PostRequestDTO request) {
        return postService.create(request);
    }

    /**
     * 글을 수정한다.
     *
     * @param slug 수정할 글 주소
     * @param request 수정할 글 내용
     * @return 수정한 글 상세
     */
    @PutMapping("/{slug}")
    public PostDetailResponseDTO update(@PathVariable String slug, @Valid @RequestBody PostRequestDTO request) {
        return postService.update(slug, request);
    }

    /**
     * 글의 정리 상태만 바꾼다.
     *
     * @param slug 글 주소
     * @param request 바꿀 정리 상태
     * @return 바뀐 글 상세
     */
    @PatchMapping("/{slug}/status")
    public PostDetailResponseDTO changeStatus(@PathVariable String slug, @Valid @RequestBody PostStatusRequestDTO request) {
        return postService.changeStatus(slug, request.status());
    }

    /**
     * 글을 삭제한다.
     *
     * @param slug 삭제할 글 주소
     */
    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug) {
        postService.delete(slug);
    }
}
