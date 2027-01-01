package com.seulgae.odyssey.research.post.dto.request;

import com.seulgae.odyssey.research.post.repository.Post;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 글의 정리 상태만 바꾸는 요청 본문을 전달한다.
 *
 * @param status 바꿀 정리 상태(draft, done, unused)
 * @author 길태형
 * @version 1.0, 글 정리 상태 추가
 * @see "None"
 */
public record PostStatusRequestDTO(
        @NotNull @Pattern(regexp = Post.STATUS_PATTERN, message = Post.STATUS_ERROR) String status) {
}
