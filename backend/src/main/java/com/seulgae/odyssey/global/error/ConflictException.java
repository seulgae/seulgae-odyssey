package com.seulgae.odyssey.global.error;

/**
 * 중복 등 현재 상태와 충돌하는 요청 (HTTP 409).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see ApiExceptionHandler
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
