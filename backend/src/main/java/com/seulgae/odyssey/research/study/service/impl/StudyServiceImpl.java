package com.seulgae.odyssey.research.study.service.impl;

import com.seulgae.odyssey.research.ResearchApiException;
import com.seulgae.odyssey.research.post.repository.Post;
import com.seulgae.odyssey.research.post.repository.PostRepository;
import com.seulgae.odyssey.research.study.dto.request.AttemptRequestDTO;
import com.seulgae.odyssey.research.study.dto.response.QuestionResponseDTO;
import com.seulgae.odyssey.research.study.dto.response.StudySetResponseDTO;
import com.seulgae.odyssey.research.study.dto.response.StudySummaryResponseDTO;
import com.seulgae.odyssey.research.study.dto.response.WrongNoteItemResponseDTO;
import com.seulgae.odyssey.research.study.repository.AttemptResult;
import com.seulgae.odyssey.research.study.repository.Question;
import com.seulgae.odyssey.research.study.repository.QuestionAttempt;
import com.seulgae.odyssey.research.study.repository.QuestionAttemptRepository;
import com.seulgae.odyssey.research.study.repository.QuestionRepository;
import com.seulgae.odyssey.research.study.repository.StudyRows;
import com.seulgae.odyssey.research.study.service.QuestionResponseAssembler;
import com.seulgae.odyssey.research.study.service.ReviewSchedule;
import com.seulgae.odyssey.research.study.service.StudyService;
import com.seulgae.odyssey.research.study.service.StudyStats;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 학습실 풀이 업무 구현이다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see StudyService
 */
@Service
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class StudyServiceImpl implements StudyService {

    private final QuestionRepository questionRepository;
    private final QuestionAttemptRepository attemptRepository;
    private final PostRepository postRepository;
    private final Clock clock;

    /**
     * 저장소와 시계를 받아 만든다.
     *
     * @param questionRepository 문제 저장소
     * @param attemptRepository 풀이 기록 저장소
     * @param postRepository 글 저장소
     * @param clock 시계
     */
    public StudyServiceImpl(QuestionRepository questionRepository, QuestionAttemptRepository attemptRepository,
                            PostRepository postRepository, Clock clock) {
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.postRepository = postRepository;
        this.clock = clock;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public StudySummaryResponseDTO summary(String category) {
        String cat = blankToNull(category);
        LocalDate today = ReviewSchedule.today(clock);
        StudyRows.Counts counts = questionRepository.counts(cat, today);
        OffsetDateTime weekStart = StudyStats.weekStart(today).atStartOfDay(ReviewSchedule.ZONE).toOffsetDateTime();
        StudyRows.Tally week = attemptRepository.tallySince(cat, weekStart);
        List<LocalDate> days = attemptRepository.recentDays().stream().map(LocalDate::parse).toList();
        List<StudySetResponseDTO> sets = questionRepository.sets(cat, today).stream()
                .map(s -> new StudySetResponseDTO(s.getSlug(), s.getTitle(), s.getStatus(), s.getCategoryId(),
                        num(s.getCount()), StudyStats.accuracy(num(s.getCorrect()), num(s.getPartial()), num(s.getAttempts())),
                        num(s.getDue())))
                .toList();
        return new StudySummaryResponseDTO(num(counts.getDue()), num(counts.getWrong()), num(counts.getFresh()),
                num(counts.getStale()), num(week.getTotal()),
                StudyStats.accuracy(num(week.getCorrect()), num(week.getPartial()), num(week.getTotal())),
                StudyStats.streak(days, today), sets);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public List<QuestionResponseDTO> queue(String mode, String post, String category, Integer limit) {
        String cat = blankToNull(category);
        int size = limit == null || limit < 1 ? MAX_QUEUE : Math.min(limit, MAX_QUEUE);
        List<Question> picked = switch (mode == null ? "" : mode) {
            case "due" -> questionRepository.findDue(cat, ReviewSchedule.today(clock), size);
            case "wrong" -> questionRepository.findWrong(cat, size);
            case "new" -> questionRepository.findNew(cat, size);
            case "mix" -> questionRepository.findMix(cat, size);
            case "post" -> {
                String slug = blankToNull(post);
                if (slug == null) {
                    throw ResearchApiException.badRequest("post 모드에는 글 주소(post)가 필요합니다.");
                }
                Post live = postRepository.findBySlug(slug)
                        .filter(p -> !p.isDeleted())
                        .orElseThrow(() -> ResearchApiException.notFound("글을 찾을 수 없습니다: " + slug));
                yield questionRepository.findByPostIdAndHiddenFalseOrderByIdAsc(live.getId());
            }
            default -> throw ResearchApiException.badRequest("mode 는 due, wrong, new, mix, post 중 하나여야 합니다.");
        };
        return toResponses(picked);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public QuestionResponseDTO recordAttempt(Long id, AttemptRequestDTO request) {
        AttemptResult result = AttemptResult.from(request.result());
        Question question = questionRepository.findForAttempt(id)
                .orElseThrow(() -> ResearchApiException.notFound("문제를 찾을 수 없습니다: " + id));
        Post post = postRepository.findById(question.getPostId())
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> ResearchApiException.notFound("문제를 찾을 수 없습니다: " + id));
        OffsetDateTime now = OffsetDateTime.now(clock);
        ReviewSchedule.State next = ReviewSchedule.apply(question.reviewState(), result, ReviewSchedule.today(clock));
        question.applyReview(next, result, now);
        attemptRepository.save(new QuestionAttempt(question.getId(), result.code(), request.answer(), now));
        return QuestionResponseAssembler.toResponse(question, post);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public List<WrongNoteItemResponseDTO> wrongNote() {
        List<Question> questions = questionRepository.findWrongNote(null);
        if (questions.isEmpty()) {
            return List.of();
        }
        Map<Long, StudyRows.WrongStats> stats = attemptRepository.wrongStats(questions.stream().map(Question::getId).toList())
                .stream().collect(Collectors.toMap(s -> s.getQuestionId().longValue(), Function.identity()));
        Map<Long, Post> posts = postsOf(questions);
        return questions.stream()
                .map(q -> {
                    StudyRows.WrongStats s = stats.get(q.getId());
                    return new WrongNoteItemResponseDTO(QuestionResponseAssembler.toResponse(q, posts.get(q.getPostId())),
                            s == null ? null : s.getLastAnswer(), s == null ? 0 : num(s.getWrongCount()));
                })
                .toList();
    }

    /* 여러 글에 걸친 문제를 응답으로 바꾼다(글은 한 번에 읽는다) */
    private List<QuestionResponseDTO> toResponses(List<Question> questions) {
        if (questions.isEmpty()) {
            return List.of();
        }
        Map<Long, Post> posts = postsOf(questions);
        return questions.stream().map(q -> QuestionResponseAssembler.toResponse(q, posts.get(q.getPostId()))).toList();
    }

    private Map<Long, Post> postsOf(List<Question> questions) {
        return postRepository.findAllById(questions.stream().map(Question::getPostId).distinct().toList()).stream()
                .collect(Collectors.toMap(Post::getId, Function.identity()));
    }

    private static long num(Number value) {
        return value == null ? 0 : value.longValue();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
