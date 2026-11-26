package com.seulgae.odyssey.global.error;

import java.util.List;

/**
 * 여러 개의 입력 오류를 한 번에 돌려줘야 할 때 사용한다. (HTTP 400, ProblemDetail.details 에 목록)
 * 예) ChatGPT 붙여넣기에서 2번째 할 일의 날짜 형식 오류 + 1번째 학습의 분량 누락
 *
 * @author seulgae
 * @version 1.1, 여러 건 오류(details) 응답 추가
 * @see ApiExceptionHandler
 */
public class InvalidRequestException extends RuntimeException {

    private final List<String> details;

    public InvalidRequestException(String message, List<String> details) {
        super(message);
        this.details = List.copyOf(details);
    }

    /**
     * 오류 목록을 돌려준다.
     *
     * @return "할 일 #2: ..." 형식의 오류 메시지 목록
     */
    public List<String> getDetails() {
        return details;
    }
}
