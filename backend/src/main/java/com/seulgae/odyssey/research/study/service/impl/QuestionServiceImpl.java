package com.seulgae.odyssey.research.study.service.impl;

import com.seulgae.odyssey.research.ResearchApiException;
import com.seulgae.odyssey.research.post.repository.Post;
import com.seulgae.odyssey.research.post.repository.PostRepository;
import com.seulgae.odyssey.research.study.dto.request.QuestionBatchRequestDTO;
import com.seulgae.odyssey.research.study.dto.request.QuestionPatchRequestDTO;
import com.seulgae.odyssey.research.study.dto.request.QuestionRequestDTO;
import com.seulgae.odyssey.research.study.dto.response.QuestionResponseDTO;
import com.seulgae.odyssey.research.study.repository.Question;
import com.seulgae.odyssey.research.study.repository.QuestionRepository;
import com.seulgae.odyssey.research.study.service.QuestionResponseAssembler;
import com.seulgae.odyssey.research.study.service.QuestionService;
import com.seulgae.odyssey.research.study.service.QuestionValidator;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 학습실 문제 업무 구현이다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionService
 */
@Service
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;
    private final PostRepository postRepository;
    private final Clock clock;

    /**
     * 저장소와 시계를 받아 만든다.
     *
     * @param questionRepository 문제 저장소
     * @param postRepository 글 저장소
     * @param clock 시계
     */
    public QuestionServiceImpl(QuestionRepository questionRepository, PostRepository postRepository, Clock clock) {
        this.questionRepository = questionRepository;
        this.postRepository = postRepository;
        this.clock = clock;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public List<QuestionResponseDTO> listForPost(String slug) {
        Post post = findLivePost(slug);
        return questionRepository.findByPostIdOrderByIdAsc(post.getId()).stream()
                .map(q -> QuestionResponseAssembler.toResponse(q, post))
                .toList();
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public List<QuestionResponseDTO> createAll(String slug, QuestionBatchRequestDTO request) {
        Post post = findLivePost(slug);
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < request.questions().size(); i++) {
            QuestionRequestDTO q = request.questions().get(i);
            if (q == null) {
                problems.add((i + 1) + "번 문제: 비었습니다.");
                continue;
            }
            for (String error : QuestionValidator.validate(q)) {
                problems.add((i + 1) + "번 문제: " + error);
            }
        }
        if (!problems.isEmpty()) {
            throw ResearchApiException.badRequest(String.join(" / ", problems));
        }
        OffsetDateTime now = now();
        List<Question> created = request.questions().stream()
                .map(q -> new Question(post.getId(), QuestionValidator.toContent(q), now))
                .toList();
        return questionRepository.saveAll(created).stream()
                .map(q -> QuestionResponseAssembler.toResponse(q, post))
                .toList();
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public QuestionResponseDTO update(Long id, QuestionRequestDTO request) {
        List<String> errors = QuestionValidator.validate(request);
        if (!errors.isEmpty()) {
            throw ResearchApiException.badRequest(String.join(" / ", errors));
        }
        Question question = findLiveQuestion(id);
        question.replaceContent(QuestionValidator.toContent(request), now());
        return QuestionResponseAssembler.toResponse(question, livePostOf(question));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public QuestionResponseDTO patch(Long id, QuestionPatchRequestDTO request) {
        if (Boolean.TRUE.equals(request.inWrongNote())) {
            throw ResearchApiException.badRequest("오답 노트에는 틀린 문제만 들어갑니다. 빼기(false)만 할 수 있습니다.");
        }
        if (Boolean.FALSE.equals(request.checked())) {
            throw ResearchApiException.badRequest("확인 표시는 true 만 보낼 수 있습니다.");
        }
        Question question = findLiveQuestion(id);
        if (request.hidden() != null) {
            question.hide(request.hidden());
        }
        if (Boolean.FALSE.equals(request.inWrongNote())) {
            question.removeFromWrongNote();
        }
        if (Boolean.TRUE.equals(request.checked())) {
            question.markChecked(now());
        }
        return QuestionResponseAssembler.toResponse(question, livePostOf(question));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void delete(Long id) {
        questionRepository.delete(findLiveQuestion(id));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public int deleteAllForPost(String slug) {
        Post post = findLivePost(slug);
        List<Question> all = questionRepository.findByPostIdOrderByIdAsc(post.getId());
        /* 풀이 기록은 외래 키 ON DELETE CASCADE 로 함께 지워집니다 */
        questionRepository.deleteAll(all);
        return all.size();
    }

    private Post findLivePost(String slug) {
        return postRepository.findBySlug(slug)
                .filter(post -> !post.isDeleted())
                .orElseThrow(() -> ResearchApiException.notFound("글을 찾을 수 없습니다: " + slug));
    }

    /* 글이 삭제된 문제는 없는 것으로 본다 */
    private Question findLiveQuestion(Long id) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> ResearchApiException.notFound("문제를 찾을 수 없습니다: " + id));
        livePostOf(question);
        return question;
    }

    private Post livePostOf(Question question) {
        return postRepository.findById(question.getPostId())
                .filter(post -> !post.isDeleted())
                .orElseThrow(() -> ResearchApiException.notFound("문제를 찾을 수 없습니다: " + question.getId()));
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }
}
