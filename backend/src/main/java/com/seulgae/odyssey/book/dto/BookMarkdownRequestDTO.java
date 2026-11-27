package com.seulgae.odyssey.book.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 문제집 md 미리보기·등록 요청.
 *
 * @param markdown (String) GPT가 만든 문제집 md
 * @param subscribe (Boolean) 등록하면서 바로 구독할지 (미리보기에서는 무시, 없으면 false)
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.controller.BookController
 */
public record BookMarkdownRequestDTO(
        @NotBlank(message = "문제집 md를 붙여넣어 주세요.")
        @Size(max = 600_000, message = "md가 너무 깁니다. (500KB 이하)")
        String markdown,
        Boolean subscribe) {

    /**
     * 바로 구독 여부.
     *
     * @return subscribe 가 true 일 때만 true
     */
    public boolean subscribeOrFalse() {
        return Boolean.TRUE.equals(subscribe);
    }
}
