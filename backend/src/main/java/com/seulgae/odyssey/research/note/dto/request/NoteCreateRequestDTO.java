package com.seulgae.odyssey.research.note.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 필기(획 묶음) 작성 요청 본문을 전달한다.
 *
 * @param anchor 붙일 블록 위치
 * @param tool 도구(pen, highlighter)
 * @param color 색(#rrggbb 소문자)
 * @param width 기본 굵기(px)
 * @param strokes 획 목록: 획마다 [x, y, 필압] 점 목록
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see NoteAnchorRequestDTO
 */
public record NoteCreateRequestDTO(
        @NotNull @Valid NoteAnchorRequestDTO anchor,
        @NotNull @Pattern(regexp = "pen|highlighter", message = "pen 또는 highlighter 여야 합니다.") String tool,
        @NotNull @Pattern(regexp = "^#[0-9a-f]{6}$", message = "#rrggbb 형식이어야 합니다.") String color,
        @NotNull @Positive @DecimalMax("200") Double width,
        @NotNull @Size(min = 1, max = NoteCreateRequestDTO.MAX_STROKES) List<List<List<Double>>> strokes) {

    /** 획 묶음 하나에 담을 수 있는 최대 획 수이다. */
    public static final int MAX_STROKES = 300;

    /**
     * 필기를 붙일 블록 위치를 전달한다. 위치 비율은 블록 바깥 여백에 쓴 필기도 받도록 범위를 넉넉히 둔다.
     *
     * @param blockIndex 블록 순번(0부터)
     * @param blockHash 블록 글자 해시(16진수)
     * @param anchorX 블록 폭 대비 가로 위치
     * @param anchorY 블록 높이 대비 세로 위치
     * @param refWidth 쓸 때의 블록 폭(px)
     * @author 길태형
     * @version 1.0, 손글씨 필기 추가
     * @see NoteCreateRequestDTO
     */
    public record NoteAnchorRequestDTO(
            @NotNull @DecimalMin("0") @DecimalMax("100000") Integer blockIndex,
            @NotNull @Pattern(regexp = "^[0-9a-f]{1,16}$", message = "16진수 해시여야 합니다.") String blockHash,
            @NotNull @DecimalMin("-50") @DecimalMax("50") Double anchorX,
            @NotNull @DecimalMin("-50") @DecimalMax("50") Double anchorY,
            @NotNull @Positive @DecimalMax("20000") Double refWidth) {
    }
}
