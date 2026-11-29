package com.seulgae.odyssey.posting.dto;

import java.util.List;

/**
 * 채용 공고 목록 한 페이지.
 *
 * @param items (List&lt;JobPostingCardDTO&gt;) 공고 카드 (최대 10건)
 * @param page (int) 현재 페이지 (0부터)
 * @param totalPages (int) 전체 페이지 수
 * @param totalElements (long) 조건에 맞는 전체 공고 수
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.service.JobPostingService
 */
public record JobPostingPageDTO(List<JobPostingCardDTO> items, int page, int totalPages, long totalElements) {
}
