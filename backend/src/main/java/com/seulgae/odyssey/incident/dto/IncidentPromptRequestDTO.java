package com.seulgae.odyssey.incident.dto;

import com.seulgae.odyssey.incident.entity.IncidentDifficulty;
import com.seulgae.odyssey.incident.entity.IncidentType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 장애 과제 출제 프롬프트 조건.
 *
 * @param type (IncidentType) 장애 유형 (ANY 면 AI 가 고름)
 * @param difficulty (IncidentDifficulty) 난이도
 * @param focus (String) 추가 요청 (예: "게시판 기능으로", "MyBatis 동적 SQL 이 들어가게")
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see com.seulgae.odyssey.incident.service.DevIncidentService#createPrompt(Long, IncidentPromptRequestDTO)
 */
public record IncidentPromptRequestDTO(
        @NotNull(message = "장애 유형을 골라 주세요") IncidentType type,
        @NotNull(message = "난이도를 골라 주세요") IncidentDifficulty difficulty,
        @Size(max = 500, message = "추가 요청은 500자 이하여야 합니다") String focus) {
}
