package com.seulgae.odyssey.global.error;

/** 중복 등 현재 상태와 충돌하는 요청 (HTTP 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
