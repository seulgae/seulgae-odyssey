package com.seulgae.odyssey.incident.dto;

import com.seulgae.odyssey.incident.entity.IncidentDifficulty;
import com.seulgae.odyssey.incident.entity.IncidentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 코딩 AI 가 준 민원 티켓으로 장애 과제 등록.
 *
 * @param type (IncidentType) 출제할 때 고른 유형
 * @param difficulty (IncidentDifficulty) 출제할 때 고른 난이도
 * @param rawText (String) AI 답변 원문 (```json 블록 포함)
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see com.seulgae.odyssey.incident.service.DevIncidentService#create(Long, IncidentCreateRequestDTO)
 */
public record IncidentCreateRequestDTO(
        @NotNull(message = "장애 유형을 골라 주세요") IncidentType type,
        @NotNull(message = "난이도를 골라 주세요") IncidentDifficulty difficulty,
        @NotBlank(message = "AI 답변을 붙여넣어 주세요")
        @Size(max = 300_000, message = "AI 답변이 너무 깁니다") String rawText) {
}
