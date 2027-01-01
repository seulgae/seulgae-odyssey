package com.seulgae.odyssey.global.error;

import java.util.LinkedHashMap;
import java.util.Map;

import com.seulgae.odyssey.research.ResearchApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * API 오류 응답을 RFC 9457 ProblemDetail 형식으로 통일한다.
 * 프론트엔드는 detail 을 그대로 사용자에게 보여준다.
 *
 * @author seulgae
 * @version 1.3, DB 제약 위반(동시 요청) 409 응답 추가
 * @see org.springframework.http.ProblemDetail
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /** 연구소 API의 상태와 메시지를 오디세이 공통 오류 형식으로 반환한다. */
    @ExceptionHandler(ResearchApiException.class)
    public ProblemDetail handleResearch(ResearchApiException error) {
        return ProblemDetail.forStatusAndDetail(error.getStatus(), error.getMessage());
    }

    /**
     * 대상 없음 → 404.
     *
     * @param e (NotFoundException) 발생한 예외
     * @return 404 ProblemDetail
     */
    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /**
     * 공유 데이터에 대한 권한 없음 → 403.
     *
     * @param e (ForbiddenException) 발생한 예외
     * @return 403 ProblemDetail
     */
    @ExceptionHandler(ForbiddenException.class)
    public ProblemDetail handleForbidden(ForbiddenException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, e.getMessage());
    }

    /**
     * 중복 등 충돌 → 409.
     *
     * @param e (ConflictException) 발생한 예외
     * @return 409 ProblemDetail
     */
    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    /**
     * 동시 요청 등으로 DB 고유 제약에 걸림 → 409. (예: 같은 공고를 두 번 누름)
     *
     * @param e (org.springframework.dao.DataIntegrityViolationException) 발생한 예외
     * @return 409 ProblemDetail
     */
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(org.springframework.dao.DataIntegrityViolationException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "이미 처리된 요청입니다. 화면을 새로고침해 주세요.");
    }

    /**
     * 로그인 실패 → 401. 아이디가 없든 비밀번호가 틀리든 같은 메시지로 응답한다. (아이디 존재 여부 노출 방지)
     *
     * @param e (BadCredentialsException) 발생한 예외
     * @return 401 ProblemDetail
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ProblemDetail handleBadCredentials(BadCredentialsException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다.");
    }

    /**
     * 여러 건 입력 오류 → 400. 오류 목록은 details 속성에 담는다.
     *
     * @param e (InvalidRequestException) 발생한 예외
     * @return 400 ProblemDetail (details 포함)
     */
    @ExceptionHandler(InvalidRequestException.class)
    public ProblemDetail handleInvalidRequest(InvalidRequestException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        problem.setProperty("details", e.getDetails());
        return problem;
    }

    /**
     * 엔티티 규칙 위반 → 400.
     *
     * @param e (IllegalArgumentException) 발생한 예외
     * @return 400 ProblemDetail
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /**
     * {@code @Valid} 검증 실패 → 400. 첫 번째 오류를 detail 로, 필드별 오류를 errors 로 담는다.
     *
     * @param e (MethodArgumentNotValidException) 발생한 예외
     * @return 400 ProblemDetail (errors 포함)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        String first = errors.values().stream().findFirst().orElse("입력값을 확인해 주세요.");
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, first);
        problem.setProperty("errors", errors);
        return problem;
    }
}
