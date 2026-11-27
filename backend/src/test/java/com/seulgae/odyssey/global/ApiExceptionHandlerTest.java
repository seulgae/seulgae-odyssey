package com.seulgae.odyssey.global;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.error.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ProblemDetail;

class ApiExceptionHandlerTest {

    @Test
    void uniqueViolationFromRaceIsConflict() {
        ProblemDetail problem = new ApiExceptionHandler()
                .handleDataIntegrity(new DataIntegrityViolationException("duplicate key value violates unique constraint"));

        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getDetail()).isEqualTo("이미 처리된 요청입니다. 화면을 새로고침해 주세요.");
    }
}
