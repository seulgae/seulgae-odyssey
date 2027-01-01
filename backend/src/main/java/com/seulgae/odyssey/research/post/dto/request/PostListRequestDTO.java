package com.seulgae.odyssey.research.post.dto.request;

/**
 * 글 목록 조회 조건을 전달한다. 쿼리 문자열에서 {@code @ModelAttribute} 로 바인딩한다.
 *
 * @param status 정리 상태(draft, done, 생략하면 done)
 * @param category 카테고리 식별자(없으면 null)
 * @param tag 태그(없으면 null)
 * @param q 제목·요약·본문 검색어(없으면 null)
 * @param page 페이지 번호(0부터)
 * @param size 페이지 크기(생략하면 20)
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see "None"
 */
public record PostListRequestDTO(String status, String category, String tag, String q, Integer page, Integer size) {

    /** 쿼리에 size 가 없을 때 쓰는 기본 페이지 크기이다. */
    public static final int DEFAULT_SIZE = 20;

    /**
     * page 가 생략되면 0, size 가 생략되면 기본 크기를 적용한다.
     * (생성자 바인딩은 원시형 int 의 누락을 허용하지 않아 Integer 로 받는다.)
     *
     * @param status 정리 상태
     * @param category 카테고리 식별자
     * @param tag 태그
     * @param q 검색어
     * @param page 페이지 번호
     * @param size 페이지 크기
     */
    public PostListRequestDTO {
        if (status == null || status.isBlank()) {
            status = "done";
        }
        if (page == null) {
            page = 0;
        }
        if (size == null) {
            size = DEFAULT_SIZE;
        }
    }
}
