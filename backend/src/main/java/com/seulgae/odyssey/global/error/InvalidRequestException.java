package com.seulgae.odyssey.global.error;

import java.util.List;

/**
 * 여러 개의 입력 오류를 한 번에 돌려줘야 할 때 사용한다. (HTTP 400, ProblemDetail.errors 에 목록)
 * 예) ChatGPT 결과 붙여넣기에서 3번째 할 일의 날짜 형식 오류 + 1번째 학습의 분량 누락
 */
public class InvalidRequestException extends RuntimeException {

    private final List<String> details;

    public InvalidRequestException(String message, List<String> details) {
        super(message);
        this.details = List.copyOf(details);
    }

    public List<String> getDetails() {
        return details;
    }
}
