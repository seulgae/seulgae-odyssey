package com.seulgae.odyssey.posting.dto;

/**
 * 생성한 채용 공고 GPT 프롬프트.
 *
 * @param prompt (String) GPT에 붙여넣을 프롬프트
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.service.JobPostingService
 */
public record PromptResultDTO(String prompt) {
}
