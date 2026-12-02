package com.seulgae.odyssey.incident.dto;

import com.seulgae.odyssey.incident.entity.IncidentStage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 장애 과제 API 의 작은 요청·응답 모음.
 *
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see com.seulgae.odyssey.incident.controller.DevIncidentController
 */
public final class IncidentMiscDTOs {

    private IncidentMiscDTOs() {
    }

    /**
     * AI 에 붙여넣을 프롬프트.
     *
     * @param prompt (String) 프롬프트
     */
    public record PromptDTO(String prompt) {
    }

    /**
     * 처리 단계 옮기기.
     *
     * @param stage (IncidentStage) 옮길 단계 (DONE 은 검증 통과로만)
     */
    public record StageRequestDTO(@NotNull(message = "단계를 골라 주세요") IncidentStage stage) {
    }

    /**
     * 장애 보고서 쓰기. 비운 칸은 지운다.
     *
     * @param symptom (String) 현상 (재현 결과)
     * @param cause (String) 원인
     * @param fix (String) 조치
     * @param measure (String) 전후 수치
     */
    public record ReportRequestDTO(
            @Size(max = 4000, message = "현상은 4000자 이하여야 합니다") String symptom,
            @Size(max = 4000, message = "원인은 4000자 이하여야 합니다") String cause,
            @Size(max = 4000, message = "조치는 4000자 이하여야 합니다") String fix,
            @Size(max = 4000, message = "전후 수치는 4000자 이하여야 합니다") String measure) {
    }

    /**
     * 검증 결과 붙여넣기.
     *
     * @param rawText (String) AI 답변 원문
     */
    public record RawTextRequestDTO(
            @NotBlank(message = "AI 답변을 붙여넣어 주세요")
            @Size(max = 100_000, message = "AI 답변이 너무 깁니다") String rawText) {
    }
}
