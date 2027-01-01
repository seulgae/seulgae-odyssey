package com.seulgae.odyssey.research;

import org.springframework.http.HttpStatus;

/**
 * HTTP 상태를 함께 담는 업무 예외이다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see com.seulgae.odyssey.global.error.ApiExceptionHandler
 */
public class ResearchApiException extends RuntimeException {

    private final HttpStatus status;

    /**
     * 상태와 메시지로 예외를 만든다.
     *
     * @param status 응답에 쓸 HTTP 상태
     * @param message 응답 본문에 담을 메시지
     */
    public ResearchApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    /**
     * 응답에 쓸 HTTP 상태를 반환한다.
     *
     * @return HTTP 상태
     */
    public HttpStatus getStatus() {
        return status;
    }

    /**
     * 404 응답용 예외를 만든다.
     *
     * @param message 응답 메시지
     * @return 404 예외
     */
    public static ResearchApiException notFound(String message) {
        return new ResearchApiException(HttpStatus.NOT_FOUND, message);
    }

    /**
     * 409 응답용 예외를 만든다.
     *
     * @param message 응답 메시지
     * @return 409 예외
     */
    public static ResearchApiException conflict(String message) {
        return new ResearchApiException(HttpStatus.CONFLICT, message);
    }

    /**
     * 403 응답용 예외를 만든다.
     *
     * @param message 응답 메시지
     * @return 403 예외
     */
    public static ResearchApiException forbidden(String message) {
        return new ResearchApiException(HttpStatus.FORBIDDEN, message);
    }

    /**
     * 400 응답용 예외를 만든다.
     *
     * @param message 응답 메시지
     * @return 400 예외
     */
    public static ResearchApiException badRequest(String message) {
        return new ResearchApiException(HttpStatus.BAD_REQUEST, message);
    }
}
