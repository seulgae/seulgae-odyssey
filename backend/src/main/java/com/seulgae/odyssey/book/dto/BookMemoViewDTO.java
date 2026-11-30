package com.seulgae.odyssey.book.dto;

import java.time.OffsetDateTime;

/**
 * 메모 하나와 맥락, AI 설명.
 *
 * @param id (Long) 메모 ID
 * @param content (String) 메모 내용
 * @param chapterSeq (Integer) 챕터 순번
 * @param chapterTitle (String) 챕터 제목
 * @param questionId (Long) 연결된 문제 ID
 * @param questionSeq (Integer) 연결된 문제 번호 (책 전체 순번)
 * @param explanation (String) AI 설명 (아직 없으면 null)
 * @param createdAt (OffsetDateTime) 남긴 시각
 * @author seulgae
 * @version 1.0, 문제집 메모
 * @see com.seulgae.odyssey.book.service.BookMemoService
 */
public record BookMemoViewDTO(Long id, String content, Integer chapterSeq, String chapterTitle, Long questionId,
                              Integer questionSeq, String explanation, OffsetDateTime createdAt) {
}
