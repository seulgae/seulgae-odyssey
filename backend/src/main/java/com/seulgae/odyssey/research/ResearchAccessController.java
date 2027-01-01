package com.seulgae.odyssey.research;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 연결된 회원이 연구소 화면을 열 수 있는지 확인한다. */
@RestController
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class ResearchAccessController {
    /** 접근 가능하면 응답 본문 없이 성공을 반환한다. */
    @GetMapping("/api/v1/research/lab/access")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void access() {
    }
}
