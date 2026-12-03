package com.seulgae.odyssey.book.controller;

import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.book.dto.AnswerRequestDTO;
import com.seulgae.odyssey.book.dto.BookBulkDeleteRequestDTO;
import com.seulgae.odyssey.book.dto.BookBulkDeleteResultDTO;
import com.seulgae.odyssey.book.dto.BookCardDTO;
import com.seulgae.odyssey.book.dto.BookCreateResultDTO;
import com.seulgae.odyssey.book.dto.BookDetailDTO;
import com.seulgae.odyssey.book.dto.BookInfoRequestDTO;
import com.seulgae.odyssey.book.dto.BookMarkdownRequestDTO;
import com.seulgae.odyssey.book.dto.BookMemoRequestDTO;
import com.seulgae.odyssey.book.dto.BookMemoViewDTO;
import com.seulgae.odyssey.book.dto.BookPageDTO;
import com.seulgae.odyssey.book.dto.BookPreviewDTO;
import com.seulgae.odyssey.book.dto.ChapterViewDTO;
import com.seulgae.odyssey.book.dto.GradeResultDTO;
import com.seulgae.odyssey.book.dto.GradesRequestDTO;
import com.seulgae.odyssey.book.dto.GradingPromptDTO;
import com.seulgae.odyssey.book.dto.MyAnswerDTO;
import com.seulgae.odyssey.book.dto.UnsubscribeResultDTO;
import com.seulgae.odyssey.book.entity.BookCategory;
import com.seulgae.odyssey.book.service.BookGradingService;
import com.seulgae.odyssey.book.service.BookMemoService;
import com.seulgae.odyssey.book.service.BookService;
import com.seulgae.odyssey.book.service.BookSubscriptionService;
import com.seulgae.odyssey.global.security.LoginMember;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 문제집 서재 API. 모두 로그인이 필요하다.
 *
 * @author seulgae
 * @version 1.1, 전체 탭에서 구독한 책 제외
 * @see com.seulgae.odyssey.book.service.BookService
 */
@RestController
@RequestMapping("/api/v1/books")
public class BookController {

    private final BookService bookService;
    private final BookSubscriptionService subscriptionService;
    private final BookGradingService gradingService;
    private final BookMemoService memoService;

    public BookController(BookService bookService, BookSubscriptionService subscriptionService,
                          BookGradingService gradingService, BookMemoService memoService) {
        this.bookService = bookService;
        this.subscriptionService = subscriptionService;
        this.gradingService = gradingService;
        this.memoService = memoService;
    }

    /**
     * 서재 목록 (12권씩).
     *
     * @param me (LoginMember) 로그인 회원
     * @param q (String) 검색어
     * @param category (BookCategory) 분야 (없으면 전체)
     * @param scope (String) all(아직 구독하지 않은 책) / subscribed / mine
     * @param sort (String) latest / popular
     * @param page (int) 페이지 (0부터)
     * @return 한 페이지
     */
    @GetMapping
    public BookPageDTO list(@AuthenticationPrincipal LoginMember me, @RequestParam(required = false) String q,
                            @RequestParam(required = false) BookCategory category,
                            @RequestParam(defaultValue = "all") String scope,
                            @RequestParam(defaultValue = "latest") String sort,
                            @RequestParam(defaultValue = "0") int page) {
        return bookService.list(me.memberId(), q, category, scope, sort, page);
    }

    /**
     * AI에게 줄 "문제집 만들기" 프롬프트.
     *
     * @return {"prompt": "..."}
     */
    @GetMapping("/prompt")
    public Map<String, String> prompt() {
        return Map.of("prompt", bookService.prompt());
    }

    /**
     * md 미리보기 (저장하지 않음).
     *
     * @param request (BookMarkdownRequestDTO) md
     * @return 미리보기 (오류 포함)
     */
    @PostMapping("/preview")
    public BookPreviewDTO preview(@Valid @RequestBody BookMarkdownRequestDTO request) {
        return bookService.preview(request.markdown());
    }

    /**
     * md로 문제집을 등록한다.
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (BookMarkdownRequestDTO) md와 바로 구독 여부
     * @return 새 책 ID
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookCreateResultDTO create(@AuthenticationPrincipal LoginMember me,
                                      @Valid @RequestBody BookMarkdownRequestDTO request) {
        return bookService.create(me.memberId(), request.markdown(), request.subscribeOrFalse());
    }

    /**
     * 책 정보와 목차.
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @return 책 정보
     */
    @GetMapping("/{bookId}")
    public BookDetailDTO get(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId) {
        return bookService.get(me.memberId(), bookId);
    }

    /**
     * 챕터 본문·문제·내 답안.
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @param seq (int) 챕터 순번 (1부터)
     * @return 챕터
     */
    @GetMapping("/{bookId}/chapters/{seq}")
    public ChapterViewDTO chapter(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId,
                                  @PathVariable int seq) {
        return bookService.chapter(me.memberId(), bookId, seq);
    }

    /**
     * 제목·설명·태그·숨김 수정 (등록자만).
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @param request (BookInfoRequestDTO) 바꿀 값
     * @return 바뀐 표지
     */
    @PatchMapping("/{bookId}")
    public BookCardDTO update(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId,
                              @Valid @RequestBody BookInfoRequestDTO request) {
        return bookService.update(me.memberId(), bookId, request);
    }

    /**
     * 책 삭제 (등록자만). 구독자가 있으면 숨김으로 처리한다.
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     */
    @DeleteMapping("/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId) {
        bookService.delete(me.memberId(), bookId);
    }

    /**
     * GET /api/v1/books/mine-ids — 검색 조건에 맞는 내가 등록한 문제집 ID 전부 ("내가 등록" 탭 전체 선택).
     *
     * @param me (LoginMember) 로그인 회원
     * @param q (String) 검색어
     * @param category (BookCategory) 분야
     * @return 문제집 ID
     */
    @GetMapping("/mine-ids")
    public List<Long> mineIds(@AuthenticationPrincipal LoginMember me, @RequestParam(required = false) String q,
                              @RequestParam(required = false) BookCategory category) {
        return bookService.mineIds(me.memberId(), q, category);
    }

    /**
     * POST /api/v1/books/bulk-delete — 내가 등록한 문제집을 한 번에 지운다.
     * 내 구독은 취소(내 기록 삭제)하고, 다른 사람이 구독 중인 문제집은 숨긴다.
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (BookBulkDeleteRequestDTO) 지울 문제집 ID
     * @return 지운 수·숨긴 수
     */
    @PostMapping("/bulk-delete")
    public BookBulkDeleteResultDTO deleteSelected(@AuthenticationPrincipal LoginMember me,
                                                  @Valid @RequestBody BookBulkDeleteRequestDTO request) {
        return bookService.deleteSelected(me.memberId(), request.ids());
    }

    /**
     * 구독 (학습 진도가 함께 생긴다).
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @return 구독 후 표지
     */
    @PostMapping("/{bookId}/subscription")
    public BookCardDTO subscribe(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId) {
        return subscriptionService.subscribe(me.memberId(), bookId);
    }

    /**
     * 구독 취소 (학습 진도·답안·채점 기록·메모 삭제).
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @return 책까지 지워졌는지
     */
    @DeleteMapping("/{bookId}/subscription")
    public UnsubscribeResultDTO unsubscribe(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId) {
        return subscriptionService.unsubscribe(me.memberId(), bookId);
    }

    /**
     * 답 제출 (다시 내면 덮어씀).
     *
     * @param me (LoginMember) 로그인 회원
     * @param questionId (Long) 문제 ID
     * @param request (AnswerRequestDTO) 객관식 번호 또는 서술형 답안
     * @return 내 답안
     */
    @PutMapping("/questions/{questionId}/answer")
    public MyAnswerDTO submit(@AuthenticationPrincipal LoginMember me, @PathVariable Long questionId,
                              @Valid @RequestBody AnswerRequestDTO request) {
        return subscriptionService.submit(me.memberId(), questionId, request);
    }

    /**
     * 채점을 기다리는 내 서술형 답안과 설명 대기 메모로 AI 채점 프롬프트를 만든다.
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @param chapter (Integer) 이 챕터만 (없으면 책 전체)
     * @return 프롬프트와 대기 답안 수
     */
    @GetMapping("/{bookId}/grading-prompt")
    public GradingPromptDTO gradingPrompt(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId,
                                          @RequestParam(required = false) Integer chapter) {
        return gradingService.prompt(me.memberId(), bookId, chapter);
    }

    /**
     * AI 채점 결과(점수·메모 설명)를 저장한다.
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @param request (GradesRequestDTO) AI 답변 원문
     * @return 저장한 답안·메모 수
     */
    @PostMapping("/{bookId}/grades")
    public GradeResultDTO applyGrades(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId,
                                      @Valid @RequestBody GradesRequestDTO request) {
        return gradingService.apply(me.memberId(), bookId, request.rawText());
    }

    /**
     * 메모를 남긴다. (채팅처럼 자유롭게)
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @param request (BookMemoRequestDTO) 내용·챕터·문제
     * @return 남긴 메모
     */
    @PostMapping("/{bookId}/memos")
    @ResponseStatus(HttpStatus.CREATED)
    public BookMemoViewDTO createMemo(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId,
                                      @Valid @RequestBody BookMemoRequestDTO request) {
        return memoService.create(me.memberId(), bookId, request);
    }

    /**
     * 책에 남긴 내 메모 (오래된 순, AI 설명 포함).
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @return 메모 목록
     */
    @GetMapping("/{bookId}/memos")
    public List<BookMemoViewDTO> memos(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId) {
        return memoService.list(me.memberId(), bookId);
    }

    /**
     * 내 메모를 지운다.
     *
     * @param me (LoginMember) 로그인 회원
     * @param memoId (Long) 메모 ID
     */
    @DeleteMapping("/memos/{memoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMemo(@AuthenticationPrincipal LoginMember me, @PathVariable Long memoId) {
        memoService.delete(me.memberId(), memoId);
    }
}
