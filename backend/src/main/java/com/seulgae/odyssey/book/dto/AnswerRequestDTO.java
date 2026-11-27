package com.seulgae.odyssey.book.dto;

import jakarta.validation.constraints.Size;

/**
 * 답 제출 요청. 객관식은 choiceNo, 서술형은 text 를 보낸다.
 *
 * @param choiceNo (Integer) 고른 보기 번호 (1부터)
 * @param text (String) 서술형 답안
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookSubscriptionService#submit(Long, Long, AnswerRequestDTO)
 */
public record AnswerRequestDTO(
        Integer choiceNo,
        @Size(max = 5000, message = "답안은 5000자 이하여야 합니다.") String text) {
}
