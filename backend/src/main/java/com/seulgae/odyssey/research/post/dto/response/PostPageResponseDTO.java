package com.seulgae.odyssey.research.post.dto.response;

import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 글 목록 한 페이지를 전달한다.
 *
 * @param items 페이지의 글 목록
 * @param page 현재 페이지 번호(0부터)
 * @param size 페이지 크기
 * @param total 전체 글 수
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see PostSummaryResponseDTO
 */
public record PostPageResponseDTO(List<PostSummaryResponseDTO> items, int page, int size, long total) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 PostPageResponseDTO를 생성한다.
     *
     * @author seulgae
     * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
     * @see PostPageResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private List<PostSummaryResponseDTO> items;
        private int page;
        private int size;
        private long total;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public PostPageResponseDTO build() {
            return new PostPageResponseDTO(items, page, size, total);
        }
    }
}
