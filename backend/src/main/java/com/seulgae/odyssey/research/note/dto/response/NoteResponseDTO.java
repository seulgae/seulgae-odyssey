package com.seulgae.odyssey.research.note.dto.response;

import com.fasterxml.jackson.annotation.JsonRawValue;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 필기(획 묶음) 하나를 전달한다. 획 목록은 저장한 JSON 을 그대로 배열로 싣는다.
 *
 * @param id 필기 식별자
 * @param blockIndex 블록 순번
 * @param blockHash 블록 글자 해시
 * @param anchorX 블록 폭 대비 가로 위치
 * @param anchorY 블록 높이 대비 세로 위치
 * @param refWidth 쓸 때의 블록 폭(px)
 * @param tool 도구
 * @param color 색
 * @param width 기본 굵기(px)
 * @param strokes 획 목록 JSON
 * @param resolved 반영함 표시
 * @param createdAt 작성 시각
 * @param updatedAt 수정 시각
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see "None"
 */
public record NoteResponseDTO(Long id, int blockIndex, String blockHash, double anchorX, double anchorY,
                              double refWidth, String tool, String color, double width,
                              @JsonRawValue String strokes, boolean resolved,
                              OffsetDateTime createdAt, OffsetDateTime updatedAt) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 NoteResponseDTO를 생성한다.
     *
     * @author 길태형
     * @version 1.0, 손글씨 필기 추가
     * @see NoteResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private Long id;
        private int blockIndex;
        private String blockHash;
        private double anchorX;
        private double anchorY;
        private double refWidth;
        private String tool;
        private String color;
        private double width;
        private String strokes;
        private boolean resolved;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public NoteResponseDTO build() {
            return new NoteResponseDTO(id, blockIndex, blockHash, anchorX, anchorY, refWidth, tool, color, width,
                    strokes, resolved, createdAt, updatedAt);
        }
    }
}
