package com.seulgae.odyssey.book.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.seulgae.odyssey.book.dto.GradeResultDTO;
import com.seulgae.odyssey.book.dto.GradingPromptDTO;
import com.seulgae.odyssey.book.entity.Book;
import com.seulgae.odyssey.book.entity.BookAnswer;
import com.seulgae.odyssey.book.entity.BookChapter;
import com.seulgae.odyssey.book.entity.BookQuestion;
import com.seulgae.odyssey.book.entity.QuestionType;
import com.seulgae.odyssey.book.repository.BookAnswerRepository;
import com.seulgae.odyssey.book.repository.BookChapterRepository;
import com.seulgae.odyssey.book.repository.BookQuestionRepository;
import com.seulgae.odyssey.book.repository.BookRepository;
import com.seulgae.odyssey.book.repository.BookSubscriptionRepository;
import com.seulgae.odyssey.book.service.BookGradingService;
import com.seulgae.odyssey.global.error.ForbiddenException;
import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.global.error.NotFoundException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * GPT 채점 서비스 구현.
 * 결과 JSON은 모두 검사한 뒤 한꺼번에 저장한다. (일부만 저장되는 일이 없도록)
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookGradingService
 */
@Service
@Transactional(readOnly = true)
public class BookGradingServiceImpl implements BookGradingService {

    private static final String TEMPLATE_PATH = "prompts/book-grading.md";
    private static final int MAX_FEEDBACK = 2000;
    private static final Pattern JSON_BLOCK = Pattern.compile("```(?:json)?\\s*\\n(.*?)\\n\\s*```", Pattern.DOTALL);

    private final BookRepository bookRepository;
    private final BookChapterRepository chapterRepository;
    private final BookQuestionRepository questionRepository;
    private final BookSubscriptionRepository subscriptionRepository;
    private final BookAnswerRepository answerRepository;
    private final JsonMapper json = JsonMapper.builder().build();
    private final String template;

    public BookGradingServiceImpl(BookRepository bookRepository, BookChapterRepository chapterRepository,
                                  BookQuestionRepository questionRepository,
                                  BookSubscriptionRepository subscriptionRepository,
                                  BookAnswerRepository answerRepository) {
        this.bookRepository = bookRepository;
        this.chapterRepository = chapterRepository;
        this.questionRepository = questionRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.answerRepository = answerRepository;
        this.template = loadTemplate();
    }

    @Override
    public GradingPromptDTO prompt(Long memberId, Long bookId, Integer chapterSeq) {
        Book book = subscribedBook(memberId, bookId);
        List<BookQuestion> essays = essayQuestions(bookId);
        if (chapterSeq != null) {
            Long chapterId = chapterRepository.findByBookIdAndSeq(bookId, chapterSeq)
                    .map(BookChapter::getId)
                    .orElseThrow(() -> new NotFoundException("챕터를 찾을 수 없습니다."));
            essays = essays.stream().filter(q -> q.getChapterId().equals(chapterId)).toList();
        }
        Map<Long, BookAnswer> answers = myAnswers(memberId, essays);

        StringBuilder items = new StringBuilder();
        int pending = 0;
        for (BookQuestion q : essays) {
            BookAnswer answer = answers.get(q.getId());
            if (answer == null || !answer.isPendingGrade()) {
                continue;
            }
            pending++;
            items.append("\n---\n\"questionId\": ").append(q.getId()).append('\n')
                    .append("질문: ").append(q.getQuestion()).append('\n')
                    .append("모범답안: ").append(q.getModelAnswer()).append('\n');
            List<String> criteria = q.criteria();
            if (!criteria.isEmpty()) {
                items.append("채점 기준:\n");
                criteria.forEach(c -> items.append("- ").append(c).append('\n'));
            }
            items.append("내 답안:\n").append(answer.getAnswerText()).append('\n');
        }
        if (pending == 0) {
            return new GradingPromptDTO("", 0);
        }
        String prompt = template.replace("{{BOOK_TITLE}}", book.getTitle()).replace("{{ITEMS}}", items.toString());
        return new GradingPromptDTO(prompt, pending);
    }

    @Override
    @Transactional
    public GradeResultDTO apply(Long memberId, Long bookId, String rawText) {
        subscribedBook(memberId, bookId);
        Map<Long, BookAnswer> answers = myAnswers(memberId, essayQuestions(bookId));

        List<String> errors = new ArrayList<>();
        JsonNode grades = readGrades(rawText, errors);
        List<Runnable> updates = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        if (grades != null) {
            int index = 0;
            for (JsonNode grade : grades) {
                index++;
                String where = "채점 #" + index;
                JsonNode id = grade.get("questionId");
                JsonNode score = grade.get("score");
                JsonNode feedback = grade.get("feedback");
                if (id == null || !id.canConvertToLong()) {
                    errors.add(where + ": questionId가 필요합니다");
                    continue;
                }
                long questionId = id.asLong();
                BookAnswer answer = answers.get(questionId);
                if (answer == null) {
                    errors.add(where + ": questionId " + questionId + "는 이 문제집의 내 서술형 답안이 아닙니다");
                    continue;
                }
                if (!seen.add(questionId)) {
                    errors.add(where + ": questionId " + questionId + "가 두 번 나옵니다");
                    continue;
                }
                if (score == null || !score.isIntegralNumber() || score.asInt() < 0 || score.asInt() > 100) {
                    errors.add(where + ": score는 0~100 정수여야 합니다");
                    continue;
                }
                String feedbackText = feedback == null || feedback.isNull() ? null
                        : feedback.isString() ? feedback.asString().strip() : feedback.toString();
                if (feedbackText != null && feedbackText.length() > MAX_FEEDBACK) {
                    errors.add(where + ": feedback은 2000자 이하여야 합니다");
                    continue;
                }
                int value = score.asInt();
                updates.add(() -> answer.grade(value, feedbackText));
            }
            if (index == 0) {
                errors.add("grades가 비어 있습니다");
            }
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("채점 결과에 오류가 있습니다.", errors);
        }
        updates.forEach(Runnable::run);
        return new GradeResultDTO(updates.size());
    }

    // ```json 블록이 있으면 그 안을, 없으면 맨 바깥 { ... } 를 읽는다
    private JsonNode readGrades(String rawText, List<String> errors) {
        String text = rawText == null ? "" : rawText.replace("\r\n", "\n");
        Matcher block = JSON_BLOCK.matcher(text);
        String body;
        if (block.find()) {
            body = block.group(1);
        } else {
            int start = text.indexOf('{');
            int end = text.lastIndexOf('}');
            if (start < 0 || end <= start) {
                errors.add("JSON을 찾을 수 없습니다. GPT 답변의 ```json 블록을 그대로 붙여넣어 주세요");
                return null;
            }
            body = text.substring(start, end + 1);
        }
        JsonNode root;
        try {
            root = json.readTree(body);
        } catch (JacksonException e) {
            errors.add("JSON 형식 오류 (쉼표·따옴표·괄호를 확인하세요)");
            return null;
        }
        JsonNode grades = root == null ? null : root.get("grades");
        if (grades == null || !grades.isArray()) {
            errors.add("grades 배열이 필요합니다");
            return null;
        }
        return grades;
    }

    private Book subscribedBook(Long memberId, Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new NotFoundException("문제집을 찾을 수 없습니다."));
        if (subscriptionRepository.findByBookIdAndMemberId(bookId, memberId).isEmpty()) {
            throw new ForbiddenException("구독한 문제집만 채점할 수 있습니다.");
        }
        return book;
    }

    private List<BookQuestion> essayQuestions(Long bookId) {
        return questionRepository.findByBookIdOrderBySeq(bookId).stream()
                .filter(q -> q.getType() == QuestionType.ESSAY)
                .toList();
    }

    private Map<Long, BookAnswer> myAnswers(Long memberId, List<BookQuestion> questions) {
        return answerRepository.findByMemberIdAndQuestionIdIn(memberId,
                        questions.stream().map(BookQuestion::getId).toList()).stream()
                .collect(Collectors.toMap(BookAnswer::getQuestionId, Function.identity()));
    }

    private static String loadTemplate() {
        try {
            return new ClassPathResource(TEMPLATE_PATH).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("채점 프롬프트 파일을 읽을 수 없습니다.", e);
        }
    }
}
