package com.seulgae.odyssey.research.post.service;

import com.seulgae.odyssey.research.post.dto.response.PostDetailResponseDTO;
import com.seulgae.odyssey.research.post.dto.response.PostLinkResponseDTO;
import com.seulgae.odyssey.research.post.dto.response.PostPageResponseDTO;
import com.seulgae.odyssey.research.post.dto.response.PostSummaryResponseDTO;
import com.seulgae.odyssey.research.post.repository.Post;
import java.util.List;
import org.springframework.data.domain.Page;

/**
 * 글 엔티티를 HTTP 응답 DTO로 조립한다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see PostDetailResponseDTO
 */
public final class PostResponseAssembler {

    private PostResponseAssembler() {
    }

    /**
     * 글을 목록 항목 DTO로 바꾼다.
     *
     * @param post 글 엔티티
     * @return 목록 항목 DTO
     */
    public static PostSummaryResponseDTO toSummary(Post post) {
        return PostSummaryResponseDTO.builder()
                .slug(post.getSlug())
                .title(post.getTitle())
                .summary(post.getSummary())
                .categoryId(post.getCategoryId())
                .tags(List.of(post.getTags()))
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .status(post.getStatus())
                .build();
    }

    /**
     * 글을 이전·다음 이동 링크 DTO로 바꾼다.
     *
     * @param post 글 엔티티
     * @return 링크 DTO
     */
    public static PostLinkResponseDTO toLink(Post post) {
        return PostLinkResponseDTO.builder()
                .slug(post.getSlug())
                .title(post.getTitle())
                .build();
    }

    /**
     * 글과 이전·다음 링크를 상세 DTO로 조립한다.
     *
     * @param post 글 엔티티
     * @param prev 이전 글 링크(없으면 null)
     * @param next 다음 글 링크(없으면 null)
     * @param categoryLabel 카테고리 이름(없으면 null)
     * @return 상세 DTO
     */
    public static PostDetailResponseDTO toDetail(Post post, PostLinkResponseDTO prev, PostLinkResponseDTO next,
                                                 String categoryLabel) {
        return PostDetailResponseDTO.builder()
                .slug(post.getSlug())
                .title(post.getTitle())
                .summary(post.getSummary())
                .categoryId(post.getCategoryId())
                .tags(List.of(post.getTags()))
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .categoryLabel(categoryLabel)
                .bodyMd(post.getBodyMd())
                .prev(prev)
                .next(next)
                .status(post.getStatus())
                .doneAt(post.getDoneAt())
                .build();
    }

    /**
     * 글 페이지를 목록 응답 DTO로 조립한다.
     *
     * @param result 조회한 글 페이지
     * @return 목록 응답 DTO
     */
    public static PostPageResponseDTO toPage(Page<Post> result) {
        return PostPageResponseDTO.builder()
                .items(result.map(PostResponseAssembler::toSummary).getContent())
                .page(result.getNumber())
                .size(result.getSize())
                .total(result.getTotalElements())
                .build();
    }
}
