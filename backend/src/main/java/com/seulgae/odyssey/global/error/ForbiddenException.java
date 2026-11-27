package com.seulgae.odyssey.global.error;

/**
 * 공유 데이터에서 권한이 없는 동작을 할 때 사용한다. (예: 남이 등록한 문제집 수정)
 * 대상이 모두에게 보이는 데이터라 존재를 숨길 필요가 없으므로 404 대신 403 으로 응답한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see ApiExceptionHandler
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
