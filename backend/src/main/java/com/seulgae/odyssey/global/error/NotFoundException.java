package com.seulgae.odyssey.global.error;

/**
 * 대상이 없거나, 있더라도 로그인한 회원의 데이터가 아닐 때 사용한다.
 * (남의 데이터 존재 여부를 노출하지 않기 위해 403 대신 404 로 응답)
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
