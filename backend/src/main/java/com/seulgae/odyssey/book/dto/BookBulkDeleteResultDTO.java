package com.seulgae.odyssey.book.dto;

/**
 * 내가 등록한 문제집 선택 삭제 결과.
 *
 * @param deletedCount (int) 완전히 지운 문제집 수
 * @param hiddenCount (int) 다른 사람이 구독 중이라 지우지 않고 숨긴 문제집 수
 * @author seulgae
 * @version 1.0, 내가 등록한 문제집 선택 삭제
 * @see BookBulkDeleteRequestDTO
 */
public record BookBulkDeleteResultDTO(int deletedCount, int hiddenCount) {
}
