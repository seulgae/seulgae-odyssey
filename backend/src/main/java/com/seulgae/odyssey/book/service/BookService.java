package com.seulgae.odyssey.book.service;

import java.util.List;

import com.seulgae.odyssey.book.dto.BookBulkDeleteResultDTO;
import com.seulgae.odyssey.book.dto.BookCardDTO;
import com.seulgae.odyssey.book.dto.BookCreateResultDTO;
import com.seulgae.odyssey.book.dto.BookDetailDTO;
import com.seulgae.odyssey.book.dto.BookInfoRequestDTO;
import com.seulgae.odyssey.book.dto.BookPageDTO;
import com.seulgae.odyssey.book.dto.BookPreviewDTO;
import com.seulgae.odyssey.book.dto.ChapterViewDTO;
import com.seulgae.odyssey.book.entity.BookCategory;

/**
 * 문제집 서재: 등록·검색·조회·관리.
 *
 * @author seulgae
 * @version 1.1, 전체 탭에서 구독한 책 제외
 * @see com.seulgae.odyssey.book.service.impl.BookServiceImpl
 */
public interface BookService {

    /** 목록 한 페이지의 책 수 */
    int PAGE_SIZE = 12;

    /**
     * AI에게 줄 "문제집 만들기" 프롬프트.
     *
     * @return 프롬프트 (md)
     */
    String prompt();

    /**
     * md를 검사해 미리보기를 만든다. 저장하지 않는다.
     *
     * @param markdown (String) 문제집 md
     * @return 미리보기 (오류 포함)
     */
    BookPreviewDTO preview(String markdown);

    /**
     * md로 문제집을 등록한다.
     *
     * @param memberId (Long) 등록하는 회원 ID
     * @param markdown (String) 문제집 md
     * @param subscribe (boolean) 등록하면서 바로 구독할지
     * @return 새 책 ID
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException md에 오류가 있을 때
     */
    BookCreateResultDTO create(Long memberId, String markdown, boolean subscribe);

    /**
     * 서재 목록을 검색한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param q (String) 검색어 (제목·설명·태그, 없으면 null)
     * @param category (BookCategory) 분야 (전체면 null)
     * @param scope (String) all(아직 구독하지 않은 책) / subscribed / mine
     * @param sort (String) latest / popular
     * @param page (int) 페이지 (0부터)
     * @return 한 페이지 (12권)
     * @exception IllegalArgumentException scope·sort 값이 잘못됐을 때
     */
    BookPageDTO list(Long memberId, String q, BookCategory category, String scope, String sort, int page);

    /**
     * 책 정보와 목차를 조회한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @return 책 정보
     * @exception com.seulgae.odyssey.global.error.NotFoundException 없거나 볼 수 없는(숨김) 책일 때
     */
    BookDetailDTO get(Long memberId, Long bookId);

    /**
     * 챕터 본문과 문제, 내 답안을 조회한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @param seq (int) 챕터 순번 (1부터)
     * @return 챕터
     * @exception com.seulgae.odyssey.global.error.NotFoundException 책·챕터가 없을 때
     */
    ChapterViewDTO chapter(Long memberId, Long bookId, int seq);

    /**
     * 제목·설명·태그·숨김을 바꾼다. (등록자만)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @param request (BookInfoRequestDTO) 바꿀 값 (null 은 그대로)
     * @return 바뀐 표지
     * @exception com.seulgae.odyssey.global.error.ForbiddenException 등록자가 아닐 때
     */
    BookCardDTO update(Long memberId, Long bookId, BookInfoRequestDTO request);

    /**
     * 책을 지운다. (등록자만) 구독자가 있으면 지우지 않고 숨긴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @exception com.seulgae.odyssey.global.error.ForbiddenException 등록자가 아닐 때
     */
    void delete(Long memberId, Long bookId);

    /**
     * 검색 조건에 맞는 내가 등록한 문제집 ID 전부. ("내가 등록" 탭의 전체 선택, 모든 페이지)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param q (String) 검색어 (없으면 전체)
     * @param category (BookCategory) 분야 (null 이면 전체)
     * @return 문제집 ID
     */
    List<Long> mineIds(Long memberId, String q, BookCategory category);

    /**
     * 내가 등록한 문제집을 한 번에 지운다. 남의 ID 는 무시한다.
     * 내가 구독 중이면 먼저 구독 취소(내 답안·메모·오답 노트·학습 진도 삭제)하고,
     * 다른 사람이 구독 중이면 그 사람의 기록을 지키려고 지우지 않고 숨긴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param ids (List&lt;Long&gt;) 지울 문제집 ID
     * @return 지운 수·숨긴 수
     */
    BookBulkDeleteResultDTO deleteSelected(Long memberId, List<Long> ids);
}
