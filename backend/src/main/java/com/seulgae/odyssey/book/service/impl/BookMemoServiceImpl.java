package com.seulgae.odyssey.book.service.impl;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.seulgae.odyssey.book.dto.BookMemoRequestDTO;
import com.seulgae.odyssey.book.dto.BookMemoViewDTO;
import com.seulgae.odyssey.book.entity.BookChapter;
import com.seulgae.odyssey.book.entity.BookMemo;
import com.seulgae.odyssey.book.entity.BookQuestion;
import com.seulgae.odyssey.book.repository.BookChapterRepository;
import com.seulgae.odyssey.book.repository.BookMemoRepository;
import com.seulgae.odyssey.book.repository.BookQuestionRepository;
import com.seulgae.odyssey.book.repository.BookRepository;
import com.seulgae.odyssey.book.repository.BookSubscriptionRepository;
import com.seulgae.odyssey.book.service.BookMemoService;
import com.seulgae.odyssey.global.error.ForbiddenException;
import com.seulgae.odyssey.global.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 문제집 메모 서비스 구현.
 *
 * @author seulgae
 * @version 1.0, 문제집 메모
 * @see com.seulgae.odyssey.book.service.BookMemoService
 */
@Service
@Transactional(readOnly = true)
public class BookMemoServiceImpl implements BookMemoService {

    private final BookRepository bookRepository;
    private final BookChapterRepository chapterRepository;
    private final BookQuestionRepository questionRepository;
    private final BookSubscriptionRepository subscriptionRepository;
    private final BookMemoRepository memoRepository;

    public BookMemoServiceImpl(BookRepository bookRepository, BookChapterRepository chapterRepository,
                               BookQuestionRepository questionRepository,
                               BookSubscriptionRepository subscriptionRepository, BookMemoRepository memoRepository) {
        this.bookRepository = bookRepository;
        this.chapterRepository = chapterRepository;
        this.questionRepository = questionRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.memoRepository = memoRepository;
    }

    @Override
    @Transactional
    public BookMemoViewDTO create(Long memberId, Long bookId, BookMemoRequestDTO request) {
        requireSubscribed(memberId, bookId);
        Integer chapterSeq = request.chapterSeq();
        Long questionId = request.questionId();
        if (questionId != null) {
            BookQuestion question = questionRepository.findById(questionId)
                    .filter(q -> q.getBookId().equals(bookId))
                    .orElseThrow(() -> new IllegalArgumentException("이 문제집의 문제가 아닙니다."));
            chapterSeq = chapterRepository.findById(question.getChapterId()).map(BookChapter::getSeq).orElse(null);
        } else if (chapterSeq != null && chapterRepository.findByBookIdAndSeq(bookId, chapterSeq).isEmpty()) {
            throw new IllegalArgumentException("이 문제집에 없는 챕터입니다.");
        }
        BookMemo memo = memoRepository.save(
                new BookMemo(bookId, memberId, chapterSeq, questionId, request.content().strip()));
        return views(bookId, List.of(memo)).get(0);
    }

    @Override
    public List<BookMemoViewDTO> list(Long memberId, Long bookId) {
        requireSubscribed(memberId, bookId);
        return views(bookId, memoRepository.findByMemberIdAndBookIdOrderById(memberId, bookId));
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long memoId) {
        BookMemo memo = memoRepository.findByIdAndMemberId(memoId, memberId)
                .orElseThrow(() -> new NotFoundException("메모를 찾을 수 없습니다."));
        memoRepository.delete(memo);
    }

    /**
     * 메모에 챕터 제목·문제 번호를 붙인다. (채점 프롬프트에서도 쓴다)
     *
     * @param chapters (List&lt;BookChapter&gt;) 책의 챕터
     * @param questions (List&lt;BookQuestion&gt;) 책의 문제
     * @param memos (List&lt;BookMemo&gt;) 메모
     * @return 화면용 메모
     */
    static List<BookMemoViewDTO> views(List<BookChapter> chapters, List<BookQuestion> questions,
                                       List<BookMemo> memos) {
        Map<Integer, String> titles = chapters.stream()
                .collect(Collectors.toMap(BookChapter::getSeq, BookChapter::getTitle));
        Map<Long, BookQuestion> byId = questions.stream()
                .collect(Collectors.toMap(BookQuestion::getId, Function.identity()));
        return memos.stream().map(m -> {
            BookQuestion q = m.getQuestionId() == null ? null : byId.get(m.getQuestionId());
            return new BookMemoViewDTO(m.getId(), m.getContent(), m.getChapterSeq(),
                    m.getChapterSeq() == null ? null : titles.get(m.getChapterSeq()),
                    q == null ? null : q.getId(), q == null ? null : q.getSeq(), m.getExplanation(),
                    m.getCreatedAt());
        }).toList();
    }

    private List<BookMemoViewDTO> views(Long bookId, List<BookMemo> memos) {
        if (memos.isEmpty()) {
            return List.of();
        }
        return views(chapterRepository.findByBookIdOrderBySeq(bookId),
                questionRepository.findByBookIdOrderBySeq(bookId), memos);
    }

    private void requireSubscribed(Long memberId, Long bookId) {
        if (!bookRepository.existsById(bookId)) {
            throw new NotFoundException("문제집을 찾을 수 없습니다.");
        }
        if (subscriptionRepository.findByBookIdAndMemberId(bookId, memberId).isEmpty()) {
            throw new ForbiddenException("구독한 문제집에만 메모를 남길 수 있습니다.");
        }
    }
}
