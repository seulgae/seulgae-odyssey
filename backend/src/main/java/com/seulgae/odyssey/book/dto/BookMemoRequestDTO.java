package com.seulgae.odyssey.book.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 메모 남기기 요청. 형식 없이 자유롭게 쓴다.
 *
 * @param content (String) 메모 내용 (2000자 이하)
 * @param chapterSeq (Integer) 보고 있던 챕터 순번 (선택)
 * @param questionId (Long) "이 문제에 메모" 로 남길 때의 문제 ID (선택)
 * @author seulgae
 * @version 1.0, 문제집 메모
 * @see com.seulgae.odyssey.book.service.BookMemoService
 */
public record BookMemoRequestDTO(
        @NotBlank(message = "메모 내용을 입력해 주세요.")
        @Size(max = 2000, message = "메모는 2000자 이하여야 합니다.") String content,
        Integer chapterSeq,
        Long questionId) {
}
