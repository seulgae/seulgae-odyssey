package com.seulgae.odyssey.research.post.dto.response;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 이전·다음 글로 이동하는 링크 정보를 전달한다.
 *
 * @param slug 글 주소
 * @param title 제목
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see "None"
 */
public record PostLinkResponseDTO(String slug, String title) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 PostLinkResponseDTO를 생성한다.
     *
     * @author seulgae
     * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
     * @see PostLinkResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private String slug;
        private String title;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public PostLinkResponseDTO build() {
            return new PostLinkResponseDTO(slug, title);
        }
    }
}
