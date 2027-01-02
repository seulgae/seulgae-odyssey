package com.seulgae.odyssey.research.post.service.impl;

import com.seulgae.odyssey.research.category.service.CategoryService;
import com.seulgae.odyssey.research.ResearchApiException;
import com.seulgae.odyssey.research.post.dto.request.PostListRequestDTO;
import com.seulgae.odyssey.research.post.dto.request.PostRequestDTO;
import com.seulgae.odyssey.research.post.dto.response.PostDetailResponseDTO;
import com.seulgae.odyssey.research.post.dto.response.PostLinkResponseDTO;
import com.seulgae.odyssey.research.post.dto.response.PostPageResponseDTO;
import com.seulgae.odyssey.research.post.repository.Post;
import com.seulgae.odyssey.research.post.repository.PostRepository;
import com.seulgae.odyssey.research.post.service.PostResponseAssembler;
import com.seulgae.odyssey.research.post.service.PostService;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 글 목록·상세·작성·수정·삭제 업무 규칙을 처리한다.
 *
 * @author seulgae
 * @version 1.3, 저장할 때 카테고리를 이름으로 찾거나 만듦
 * @see PostService
 */
@Service
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class PostServiceImpl implements PostService {

    static final int MAX_PAGE_SIZE = 50;

    private final PostRepository postRepository;
    private final CategoryService categoryService;
    private final Clock clock;

    /**
     * 글 처리에 필요한 저장소와 시계를 주입받는다.
     *
     * @param postRepository 글 저장소
     * @param categoryService 카테고리 서비스(이름으로 찾거나 만들기)
     * @param clock 시간 기준
     */
    public PostServiceImpl(PostRepository postRepository, CategoryService categoryService, Clock clock) {
        this.postRepository = postRepository;
        this.categoryService = categoryService;
        this.clock = clock;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public PostPageResponseDTO list(PostListRequestDTO request) {
        int safeSize = Math.min(Math.max(request.size(), 1), MAX_PAGE_SIZE);
        Page<Post> result = postRepository.search(request.status(), blankToNull(request.category()), blankToNull(request.tag()),
                blankToNull(request.q()), PageRequest.of(Math.max(request.page(), 0), safeSize));
        return PostResponseAssembler.toPage(result);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public PostDetailResponseDTO get(String slug) {
        Post post = findLive(slug);
        PostLinkResponseDTO prev = postRepository.findOlder(post.getStatus(), post.getCreatedAt(), post.getId())
                .map(PostResponseAssembler::toLink).orElse(null);
        PostLinkResponseDTO next = postRepository.findNewer(post.getStatus(), post.getCreatedAt(), post.getId())
                .map(PostResponseAssembler::toLink).orElse(null);
        return PostResponseAssembler.toDetail(post, prev, next, categoryService.labelOf(post.getCategoryId()).orElse(null));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public PostDetailResponseDTO create(PostRequestDTO request) {
        // 삭제된 글의 slug 도 다시 쓰지 않는다 (복구 경로 보존)
        if (postRepository.existsBySlug(request.slug())) {
            throw ResearchApiException.conflict("이미 있는 주소(slug)입니다: " + request.slug());
        }
        String categoryId = categoryService.resolve(request.categoryId(), request.categoryName());
        Post post = new Post(request.slug(), request.title().strip(), request.summary().strip(), request.bodyMd(),
                categoryId, tags(request), request.status(), OffsetDateTime.now(clock));
        postRepository.save(post);
        return get(post.getSlug());
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public PostDetailResponseDTO update(String slug, PostRequestDTO request) {
        Post post = findLiveForWrite(slug);
        if (!slug.equals(request.slug())) {
            throw ResearchApiException.badRequest("주소(slug)는 바꿀 수 없습니다.");
        }
        String categoryId = categoryService.resolve(request.categoryId(), request.categoryName());
        post.update(request.title().strip(), request.summary().strip(), request.bodyMd(), categoryId,
                tags(request), request.status(), OffsetDateTime.now(clock));
        return get(slug);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public PostDetailResponseDTO changeStatus(String slug, String status) {
        findLiveForWrite(slug).changeStatus(status, OffsetDateTime.now(clock));
        return get(slug);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void delete(String slug) {
        Post post = findLiveForWrite(slug);
        post.markDeleted(OffsetDateTime.now(clock));
    }

    private Post findLive(String slug) {
        return postRepository.findBySlug(slug)
                .filter(post -> !post.isDeleted())
                .orElseThrow(() -> ResearchApiException.notFound("글을 찾을 수 없습니다: " + slug));
    }

    private Post findLiveForWrite(String slug) {
        return postRepository.findLockedBySlug(slug)
                .filter(post -> !post.isDeleted())
                .orElseThrow(() -> ResearchApiException.notFound("글을 찾을 수 없습니다: " + slug));
    }

    private static String[] tags(PostRequestDTO request) {
        return request.tags().stream().map(String::strip).distinct().toArray(String[]::new);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
