package com.seulgae.odyssey.global.health;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 프론트엔드 ↔ 백엔드 HTTP 통신 확인용 최소 API.
 * DB 상태는 포함하지 않는다. (DB 포함 상태는 /actuator/health 담당)
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
