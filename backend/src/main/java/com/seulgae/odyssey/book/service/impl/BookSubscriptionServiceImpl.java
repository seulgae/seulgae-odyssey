package com.seulgae.odyssey.book.service.impl;

import java.util.Map;
import java.util.stream.Collectors;

import com.seulgae.odyssey.book.dto.AnswerRequestDTO;
import com.seulgae.odyssey.book.dto.BookCardDTO;
import com.seulgae.odyssey.book.dto.MyAnswerDTO;
import com.seulgae.odyssey.book.dto.UnsubscribeResultDTO;
import com.seulgae.odyssey.book.entity.Book;
import com.seulgae.odyssey.book.entity.BookAnswer;
import com.seulgae.odyssey.book.entity.BookQuestion;
import com.seulgae.odyssey.book.entity.BookSubscription;
import com.seulgae.odyssey.book.entity.QuestionType;
import com.seulgae.odyssey.book.repository.BookAnswerRepository;
import com.seulgae.odyssey.book.repository.BookMemoRepository;
import com.seulgae.odyssey.book.repository.BookQuestionRepository;
import com.seulgae.odyssey.book.repository.BookRepository;
import com.seulgae.odyssey.book.repository.BookSubscriptionRepository;
import com.seulgae.odyssey.book.repository.BookWrongNoteRepository;
import com.seulgae.odyssey.book.service.BookSubscriptionService;
import com.seulgae.odyssey.global.error.ConflictException;
import com.seulgae.odyssey.global.error.ForbiddenException;
import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.study.entity.Study;
import com.seulgae.odyssey.study.repository.StudyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 문제집 구독·답 제출 서비스 구현.
 * 학습 진도의 현재 분량은 언제나 "제출한 문제 수"로 다시 계산한다. (어긋날 일이 없도록)
 *
 * @author seulgae
 * @version 1.1, 구독 취소 때 오답 노트도 삭제
 * @see com.seulgae.odyssey.book.service.BookSubscriptionService
 */
@Service
@Transactional(readOnly = true)
public class BookSubscriptionServiceImpl implements BookSubscriptionService {

    private final BookRepository bookRepository;
    private final BookQuestionRepository questionRepository;
    private final BookSubscriptionRepository subscriptionRepository;
    private final BookAnswerRepository answerRepository;
    private final StudyRepository studyRepository;
    private final BookMemoRepository memoRepository;
    private final BookWrongNoteRepository wrongNoteRepository;

    public BookSubscriptionServiceImpl(BookRepository bookRepository, BookQuestionRepository questionRepository,
                                       BookSubscriptionRepository subscriptionRepository,
                                       BookAnswerRepository answerRepository, StudyRepository studyRepository,
                                       BookMemoRepository memoRepository, BookWrongNoteRepository wrongNoteRepository) {
        this.bookRepository = bookRepository;
        this.questionRepository = questionRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.answerRepository = answerRepository;
        this.studyRepository = studyRepository;
        this.memoRepository = memoRepository;
        this.wrongNoteRepository = wrongNoteRepository;
    }

    @Override
    @Transactional
    public BookCardDTO subscribe(Long memberId, Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new NotFoundException("문제집을 찾을 수 없습니다."));
        if (book.isHidden() && !book.isOwnedBy(memberId)) {
            throw new NotFoundException("문제집을 찾을 수 없습니다.");
        }
        if (subscriptionRepository.findByBookIdAndMemberId(bookId, memberId).isPresent()) {
            throw new ConflictException("이미 구독 중인 문제집입니다.");
        }
        Study study = studyRepository.save(new Study(memberId, book.getTitle(), STUDY_CATEGORY, STUDY_UNIT,
                book.getQuestionCount(), 0, null, null, null));
        subscriptionRepository.save(new BookSubscription(bookId, memberId, study.getId()));
        book.increaseSubscribers();
        return BookCardDTO.of(book, memberId, study.progressPercent());
    }

    @Override
    @Transactional
    public UnsubscribeResultDTO unsubscribe(Long memberId, Long bookId) {
        if (subscriptionRepository.findByBookIdAndMemberId(bookId, memberId).isEmpty()) {
            throw new NotFoundException("구독 중인 문제집이 아닙니다.");
        }
        // 대량 삭제는 영속성 컨텍스트를 비우므로, 엔티티는 그 뒤에 다시 읽는다
        answerRepository.deleteByMemberIdAndBookId(memberId, bookId);
        memoRepository.deleteByMemberIdAndBookId(memberId, bookId);
        wrongNoteRepository.deleteByMemberIdAndBookId(memberId, bookId);

        BookSubscription subscription = subscriptionRepository.findByBookIdAndMemberId(bookId, memberId)
                .orElseThrow(() -> new NotFoundException("구독 중인 문제집이 아닙니다."));
        subscriptionRepository.delete(subscription);
        studyRepository.findById(subscription.getStudyId()).ifPresent(studyRepository::delete);

        Book book = bookRepository.findById(bookId).orElse(null);
        if (book == null) {
            return new UnsubscribeResultDTO(true);
        }
        book.decreaseSubscribers();
        if (book.isHidden() && !subscriptionRepository.existsByBookId(bookId)) {
            bookRepository.delete(book);
            return new UnsubscribeResultDTO(true);
        }
        return new UnsubscribeResultDTO(false);
    }

    @Override
    @Transactional
    public boolean unsubscribeByStudy(Long memberId, Long studyId) {
        return subscriptionRepository.findByStudyId(studyId)
                .filter(s -> s.getMemberId().equals(memberId))
                .map(s -> {
                    unsubscribe(memberId, s.getBookId());
                    return true;
                })
                .orElse(false);
    }

    @Override
    public Map<Long, Long> bookIdsByStudy(Long memberId) {
        return subscriptionRepository.findByMemberId(memberId).stream()
                .collect(Collectors.toMap(BookSubscription::getStudyId, BookSubscription::getBookId));
    }

    @Override
    @Transactional
    public MyAnswerDTO submit(Long memberId, Long questionId, AnswerRequestDTO r) {
        BookQuestion question = questionRepository.findById(questionId)
                .orElseThrow(() -> new NotFoundException("문제를 찾을 수 없습니다."));
        BookSubscription subscription = subscriptionRepository
                .findByBookIdAndMemberId(question.getBookId(), memberId)
                .orElseThrow(() -> new ForbiddenException("구독한 문제집만 답을 제출할 수 있습니다."));

        BookAnswer answer = answerRepository.findByQuestionIdAndMemberId(questionId, memberId)
                .orElseGet(() -> new BookAnswer(questionId, memberId));
        if (question.getType() == QuestionType.CHOICE) {
            int options = question.options().size();
            if (r.choiceNo() == null || r.choiceNo() < 1 || r.choiceNo() > options) {
                throw new IllegalArgumentException("보기 번호는 1~" + options + " 사이여야 합니다.");
            }
            answer.submitChoice(r.choiceNo(), question.isCorrectChoice(r.choiceNo()));
        } else {
            if (r.text() == null || r.text().isBlank()) {
                throw new IllegalArgumentException("답안을 입력해 주세요.");
            }
            answer.submitText(r.text().strip());
        }
        answerRepository.save(answer);

        studyRepository.findById(subscription.getStudyId()).ifPresent(study -> {
            long submitted = answerRepository.countSubmitted(memberId, question.getBookId());
            study.changeProgress((int) Math.min(submitted, study.getTotalAmount()));
        });
        return MyAnswerDTO.from(answer);
    }
}
