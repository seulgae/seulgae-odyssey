package com.seulgae.odyssey.book.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.seulgae.odyssey.book.dto.BookBulkDeleteResultDTO;
import com.seulgae.odyssey.book.dto.BookCardDTO;
import com.seulgae.odyssey.book.dto.BookCreateResultDTO;
import com.seulgae.odyssey.book.dto.BookDetailDTO;
import com.seulgae.odyssey.book.dto.BookInfoRequestDTO;
import com.seulgae.odyssey.book.dto.BookPageDTO;
import com.seulgae.odyssey.book.dto.BookPreviewDTO;
import com.seulgae.odyssey.book.dto.ChapterTocDTO;
import com.seulgae.odyssey.book.dto.ChapterViewDTO;
import com.seulgae.odyssey.book.dto.ParsedBookDTO;
import com.seulgae.odyssey.book.dto.ParsedChapterDTO;
import com.seulgae.odyssey.book.dto.ParsedQuestionDTO;
import com.seulgae.odyssey.book.dto.QuestionViewDTO;
import com.seulgae.odyssey.book.entity.Book;
import com.seulgae.odyssey.book.entity.BookAnswer;
import com.seulgae.odyssey.book.entity.BookCategory;
import com.seulgae.odyssey.book.entity.BookChapter;
import com.seulgae.odyssey.book.entity.BookQuestion;
import com.seulgae.odyssey.book.entity.BookSubscription;
import com.seulgae.odyssey.book.repository.BookAnswerRepository;
import com.seulgae.odyssey.book.repository.BookChapterRepository;
import com.seulgae.odyssey.book.repository.BookMemoRepository;
import com.seulgae.odyssey.book.repository.BookQuestionRepository;
import com.seulgae.odyssey.book.repository.BookRepository;
import com.seulgae.odyssey.book.repository.BookSubscriptionRepository;
import com.seulgae.odyssey.book.service.BookService;
import com.seulgae.odyssey.book.service.BookSubscriptionService;
import com.seulgae.odyssey.global.error.ForbiddenException;
import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.study.entity.Study;
import com.seulgae.odyssey.study.repository.StudyRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 문제집 서재 서비스 구현.
 * 숨긴 책은 등록자·구독자에게만 보이고, 수정·삭제는 등록자만 할 수 있다.
 *
 * @author seulgae
 * @version 1.2, 내가 등록한 문제집 선택 삭제
 * @see com.seulgae.odyssey.book.service.BookService
 */
@Service
@Transactional(readOnly = true)
public class BookServiceImpl implements BookService {

    private static final String PROMPT_PATH = "prompts/book.md";
    private static final int MAX_TAGS_LENGTH = 500;

    private final BookRepository bookRepository;
    private final BookChapterRepository chapterRepository;
    private final BookQuestionRepository questionRepository;
    private final BookSubscriptionRepository subscriptionRepository;
    private final BookAnswerRepository answerRepository;
    private final StudyRepository studyRepository;
    private final BookMemoRepository memoRepository;
    private final BookMarkdownParser parser;
    private final BookSubscriptionService subscriptionService;
    private final String prompt;

    public BookServiceImpl(BookRepository bookRepository, BookChapterRepository chapterRepository,
                           BookQuestionRepository questionRepository,
                           BookSubscriptionRepository subscriptionRepository, BookAnswerRepository answerRepository,
                           StudyRepository studyRepository, BookMemoRepository memoRepository,
                           BookMarkdownParser parser, BookSubscriptionService subscriptionService) {
        this.bookRepository = bookRepository;
        this.chapterRepository = chapterRepository;
        this.questionRepository = questionRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.answerRepository = answerRepository;
        this.studyRepository = studyRepository;
        this.memoRepository = memoRepository;
        this.parser = parser;
        this.subscriptionService = subscriptionService;
        this.prompt = loadPrompt();
    }

    @Override
    public String prompt() {
        return prompt;
    }

    @Override
    public BookPreviewDTO preview(String markdown) {
        return BookPreviewDTO.from(parser.parse(markdown));
    }

    @Override
    @Transactional
    public BookCreateResultDTO create(Long memberId, String markdown, boolean subscribe) {
        ParsedBookDTO parsed = parser.parse(markdown);
        if (!parsed.valid()) {
            throw new InvalidRequestException("문제집 md에 오류가 있습니다.", parsed.errors());
        }
        Book book = bookRepository.save(new Book(memberId, parsed.title(), parsed.category(), parsed.description(),
                parsed.tags(), parsed.introMd(), markdown));
        int questionSeq = 0;
        for (ParsedChapterDTO c : parsed.chapters()) {
            BookChapter chapter = chapterRepository.save(new BookChapter(book.getId(), c.seq(), c.title(), c.bodyMd()));
            for (ParsedQuestionDTO q : c.questions()) {
                questionRepository.save(new BookQuestion(book.getId(), chapter.getId(), ++questionSeq, q.type(),
                        q.question(), q.options(), q.answerNo(), q.modelAnswer(), q.criteria(), q.explanation()));
            }
        }
        book.replaceCounts(parsed.chapters().size(), questionSeq);
        if (subscribe) {
            subscriptionService.subscribe(memberId, book.getId());
        }
        return new BookCreateResultDTO(book.getId());
    }

    @Override
    public BookPageDTO list(Long memberId, String q, BookCategory category, String scope, String sort, int page) {
        String scopeValue = scope == null || scope.isBlank() ? "all" : scope.strip().toLowerCase(Locale.ROOT);
        if (!List.of("all", "subscribed", "mine").contains(scopeValue)) {
            throw new IllegalArgumentException("scope는 all, subscribed, mine 중 하나여야 합니다.");
        }
        Page<Book> result = bookRepository.search(memberId,
                category == null ? EnumSet.allOf(BookCategory.class) : EnumSet.of(category), likePattern(q),
                "mine".equals(scopeValue), "subscribed".equals(scopeValue), "all".equals(scopeValue),
                PageRequest.of(Math.max(0, page), PAGE_SIZE, sortOf(sort)));

        Map<Long, Integer> progress = progressByBook(memberId, result.getContent().stream().map(Book::getId).toList());
        List<BookCardDTO> items = result.getContent().stream()
                .map(book -> BookCardDTO.of(book, memberId, progress.get(book.getId())))
                .toList();
        return new BookPageDTO(items, result.getNumber(), result.getTotalPages(), result.getTotalElements());
    }

    @Override
    public BookDetailDTO get(Long memberId, Long bookId) {
        Book book = visibleBook(memberId, bookId);
        List<BookChapter> chapters = chapterRepository.findByBookIdOrderBySeq(bookId);
        List<BookQuestion> questions = questionRepository.findByBookIdOrderBySeq(bookId);
        Map<Long, Long> perChapter = questions.stream()
                .collect(Collectors.groupingBy(BookQuestion::getChapterId, Collectors.counting()));
        List<ChapterTocDTO> toc = chapters.stream()
                .map(c -> new ChapterTocDTO(c.getSeq(), c.getTitle(), perChapter.getOrDefault(c.getId(), 0L).intValue()))
                .toList();
        int pending = (int) answerRepository.findByMemberIdAndQuestionIdIn(memberId,
                        questions.stream().map(BookQuestion::getId).toList()).stream()
                .filter(BookAnswer::isPendingGrade).count();
        BookCardDTO card = BookCardDTO.of(book, memberId, progressByBook(memberId, List.of(bookId)).get(bookId));
        int pendingMemos = (int) memoRepository.countByMemberIdAndBookIdAndExplanationIsNull(memberId, bookId);
        return BookDetailDTO.of(card, book.getIntroMd(), pending, pendingMemos, toc);
    }

    @Override
    public ChapterViewDTO chapter(Long memberId, Long bookId, int seq) {
        Book book = visibleBook(memberId, bookId);
        BookChapter chapter = chapterRepository.findByBookIdAndSeq(bookId, seq)
                .orElseThrow(() -> new NotFoundException("챕터를 찾을 수 없습니다."));
        List<BookQuestion> questions = questionRepository.findByChapterIdOrderBySeq(chapter.getId());
        Map<Long, BookAnswer> mine = answerRepository.findByMemberIdAndQuestionIdIn(memberId,
                        questions.stream().map(BookQuestion::getId).toList()).stream()
                .collect(Collectors.toMap(BookAnswer::getQuestionId, Function.identity()));
        List<QuestionViewDTO> views = questions.stream()
                .map(q -> QuestionViewDTO.of(q, mine.get(q.getId())))
                .toList();
        return new ChapterViewDTO(chapter.getSeq(), chapter.getTitle(), chapter.getBodyMd(), views,
                seq > 1, seq < book.getChapterCount());
    }

    @Override
    @Transactional
    public BookCardDTO update(Long memberId, Long bookId, BookInfoRequestDTO r) {
        Book book = ownedBook(memberId, bookId);
        String title = r.title() == null ? book.getTitle() : r.title().strip();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("제목을 입력해 주세요.");
        }
        String description = r.description() == null ? book.getDescription() : r.description();
        List<String> tags = r.tags() == null ? book.tagList() : r.tags();
        if (String.join(",", tags.stream().filter(java.util.Objects::nonNull).map(String::strip).toList()).length()
                > MAX_TAGS_LENGTH) {
            throw new IllegalArgumentException("태그는 모두 합쳐 500자 이하여야 합니다.");
        }
        book.changeInfo(title, description, tags);
        if (r.hidden() != null) {
            book.changeHidden(r.hidden());
        }
        return BookCardDTO.of(book, memberId, progressByBook(memberId, List.of(bookId)).get(bookId));
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long bookId) {
        Book book = ownedBook(memberId, bookId);
        // 카운터는 동시 구독에서 어긋날 수 있으므로, 남의 기록을 지우지 않도록 실제 구독 행으로 판단한다
        if (!subscriptionRepository.existsByBookId(bookId)) {
            bookRepository.delete(book);
        } else {
            book.changeHidden(true);
        }
    }

    @Override
    public List<Long> mineIds(Long memberId, String q, BookCategory category) {
        return bookRepository.search(memberId,
                        category == null ? EnumSet.allOf(BookCategory.class) : EnumSet.of(category), likePattern(q),
                        true, false, false, Pageable.unpaged())
                .getContent().stream().map(Book::getId).toList();
    }

    @Override
    @Transactional
    public BookBulkDeleteResultDTO deleteSelected(Long memberId, List<Long> ids) {
        int deleted = 0;
        int hidden = 0;
        for (Long id : new LinkedHashSet<>(ids)) {
            Book book = bookRepository.findById(id).orElse(null);
            if (book == null || !book.isOwnedBy(memberId)) {
                continue;
            }
            if (subscriptionRepository.findByBookIdAndMemberId(id, memberId).isPresent()) {
                subscriptionService.unsubscribe(memberId, id);
            }
            // 구독 취소의 대량 삭제가 영속성 컨텍스트를 비우므로 다시 읽는다 (숨긴 책이면 이미 지워졌을 수 있다)
            book = bookRepository.findById(id).orElse(null);
            if (book == null) {
                deleted++;
            } else if (!subscriptionRepository.existsByBookId(id)) {
                bookRepository.delete(book);
                deleted++;
            } else {
                book.changeHidden(true);
                hidden++;
            }
        }
        return new BookBulkDeleteResultDTO(deleted, hidden);
    }

    // 숨긴 책은 등록자·구독자만 볼 수 있다. 그 외에는 존재 자체를 숨긴다(404).
    private Book visibleBook(Long memberId, Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new NotFoundException("문제집을 찾을 수 없습니다."));
        if (book.isHidden() && !book.isOwnedBy(memberId)
                && subscriptionRepository.findByBookIdAndMemberId(bookId, memberId).isEmpty()) {
            throw new NotFoundException("문제집을 찾을 수 없습니다.");
        }
        return book;
    }

    private Book ownedBook(Long memberId, Long bookId) {
        Book book = visibleBook(memberId, bookId);
        if (!book.isOwnedBy(memberId)) {
            throw new ForbiddenException("등록한 사람만 수정·삭제할 수 있습니다.");
        }
        return book;
    }

    // 구독 중인 책의 진행률 (책 ID → %)
    private Map<Long, Integer> progressByBook(Long memberId, List<Long> bookIds) {
        if (bookIds.isEmpty()) {
            return Map.of();
        }
        List<BookSubscription> subscriptions = subscriptionRepository.findByMemberIdAndBookIdIn(memberId, bookIds);
        Map<Long, Study> studies = studyRepository.findAllById(
                        subscriptions.stream().map(BookSubscription::getStudyId).toList()).stream()
                .collect(Collectors.toMap(Study::getId, Function.identity()));
        return subscriptions.stream().collect(Collectors.toMap(BookSubscription::getBookId,
                s -> Optional.ofNullable(studies.get(s.getStudyId())).map(Study::progressPercent).orElse(0)));
    }

    // 검색어를 소문자 LIKE 패턴으로 바꾼다. % _ \ 는 글자 그대로 찾도록 이스케이프한다.
    private static String likePattern(String q) {
        if (q == null || q.isBlank()) {
            return "%";
        }
        String escaped = q.strip().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static Sort sortOf(String sort) {
        if (sort == null || sort.isBlank() || "latest".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        }
        if ("popular".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Order.desc("subscriberCount"), Sort.Order.desc("id"));
        }
        throw new IllegalArgumentException("sort는 latest 또는 popular 여야 합니다.");
    }

    private static String loadPrompt() {
        try {
            return new ClassPathResource(PROMPT_PATH).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("문제집 프롬프트 파일을 읽을 수 없습니다.", e);
        }
    }
}
