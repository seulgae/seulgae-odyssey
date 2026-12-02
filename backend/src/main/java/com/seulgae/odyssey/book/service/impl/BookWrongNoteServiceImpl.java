package com.seulgae.odyssey.book.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.seulgae.odyssey.book.dto.BookMemoViewDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNoteBookDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNoteItemDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNotePromptDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNoteSupplementResultDTO;
import com.seulgae.odyssey.book.entity.Book;
import com.seulgae.odyssey.book.entity.BookAnswer;
import com.seulgae.odyssey.book.entity.BookChapter;
import com.seulgae.odyssey.book.entity.BookQuestion;
import com.seulgae.odyssey.book.entity.BookWrongNote;
import com.seulgae.odyssey.book.entity.QuestionType;
import com.seulgae.odyssey.book.repository.BookAnswerRepository;
import com.seulgae.odyssey.book.repository.BookChapterRepository;
import com.seulgae.odyssey.book.repository.BookMemoRepository;
import com.seulgae.odyssey.book.repository.BookQuestionRepository;
import com.seulgae.odyssey.book.repository.BookRepository;
import com.seulgae.odyssey.book.repository.BookSubscriptionRepository;
import com.seulgae.odyssey.book.repository.BookWrongNoteRepository;
import com.seulgae.odyssey.book.service.BookWrongNoteService;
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
 * 문제집 오답 노트 서비스 구현.
 *
 * @author seulgae
 * @version 1.0, 문제집 오답 노트
 * @see com.seulgae.odyssey.book.service.BookWrongNoteService
 */
@Service
@Transactional(readOnly = true)
public class BookWrongNoteServiceImpl implements BookWrongNoteService {

    private static final String TEMPLATE_PATH = "prompts/book-wrong-note.md";
    private static final int MAX_SUPPLEMENT = 6000;
    private static final Pattern JSON_BLOCK = Pattern.compile("```(?:json)?\\s*\\n(.*?)\\n\\s*```", Pattern.DOTALL);

    private final BookRepository bookRepository;
    private final BookSubscriptionRepository subscriptionRepository;
    private final BookChapterRepository chapterRepository;
    private final BookQuestionRepository questionRepository;
    private final BookAnswerRepository answerRepository;
    private final BookMemoRepository memoRepository;
    private final BookWrongNoteRepository noteRepository;
    private final JsonMapper json = JsonMapper.builder().build();
    private final String template;

    public BookWrongNoteServiceImpl(BookRepository bookRepository, BookSubscriptionRepository subscriptionRepository,
                                    BookChapterRepository chapterRepository, BookQuestionRepository questionRepository,
                                    BookAnswerRepository answerRepository, BookMemoRepository memoRepository,
                                    BookWrongNoteRepository noteRepository) {
        this.bookRepository = bookRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.chapterRepository = chapterRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.memoRepository = memoRepository;
        this.noteRepository = noteRepository;
        this.template = loadTemplate();
    }

    // 한 번 읽은 책의 데이터 (화면·프롬프트·저장이 같은 기준을 쓰게)
    private record Snapshot(Book book, List<BookChapter> chapters, List<WrongNoteItemDTO> items,
                            List<BookMemoViewDTO> memos) {
    }

    @Override
    public WrongNoteBookDTO view(Long memberId, Long bookId) {
        return toView(load(memberId, bookId));
    }

    @Override
    @Transactional
    public WrongNoteBookDTO writeNote(Long memberId, Long bookId, Long questionId, String note) {
        Snapshot snapshot = load(memberId, bookId);
        if (snapshot.items().stream().noneMatch(i -> i.questionId().equals(questionId))) {
            throw new NotFoundException("이 문제집의 틀린 문제가 아닙니다.");
        }
        BookWrongNote wrongNote = noteRepository.findByMemberIdAndQuestionId(memberId, questionId)
                .orElseGet(() -> noteRepository.save(new BookWrongNote(bookId, memberId, questionId)));
        wrongNote.writeNote(note, OffsetDateTime.now());
        noteRepository.flush();
        return toView(load(memberId, bookId));
    }

    @Override
    public WrongNotePromptDTO supplementPrompt(Long memberId, Long bookId, boolean all) {
        Snapshot snapshot = load(memberId, bookId);
        List<WrongNoteItemDTO> targets = snapshot.items().stream()
                .filter(i -> !i.resolved() && (all || i.needsSupplement()))
                .toList();
        if (targets.isEmpty()) {
            return new WrongNotePromptDTO("", 0);
        }
        String items = targets.stream().map(i -> describe(i, snapshot.memos())).collect(Collectors.joining());
        String prompt = template.replace("{{BOOK}}", snapshot.book().getTitle()).replace("{{ITEMS}}", items);
        return new WrongNotePromptDTO(prompt, targets.size());
    }

    @Override
    @Transactional
    public WrongNoteSupplementResultDTO applySupplement(Long memberId, Long bookId, String rawText) {
        Snapshot snapshot = load(memberId, bookId);
        Set<Long> wrongIds = snapshot.items().stream().map(WrongNoteItemDTO::questionId).collect(Collectors.toSet());
        List<String> errors = new ArrayList<>();
        List<Runnable> updates = new ArrayList<>();
        JsonNode supplements = readSupplements(rawText, errors);
        if (supplements != null) {
            Set<Long> seen = new HashSet<>();
            OffsetDateTime now = OffsetDateTime.now();
            int index = 0;
            for (JsonNode item : supplements) {
                index++;
                String where = "보완 #" + index;
                JsonNode id = item.get("questionId");
                if (id == null || !id.canConvertToLong()) {
                    errors.add(where + ": questionId가 필요합니다");
                    continue;
                }
                long questionId = id.asLong();
                if (!wrongIds.contains(questionId)) {
                    errors.add(where + ": questionId " + questionId + "는 이 문제집의 내 오답이 아닙니다");
                    continue;
                }
                if (!seen.add(questionId)) {
                    errors.add(where + ": questionId " + questionId + "가 두 번 나옵니다");
                    continue;
                }
                JsonNode node = item.get("supplement");
                String text = node == null || node.isNull() ? null
                        : node.isString() ? node.asString().strip() : node.toString();
                if (text == null || text.isEmpty()) {
                    errors.add(where + ": supplement가 필요합니다");
                    continue;
                }
                if (text.length() > MAX_SUPPLEMENT) {
                    errors.add(where + ": supplement는 " + MAX_SUPPLEMENT + "자 이하여야 합니다");
                    continue;
                }
                updates.add(() -> noteRepository.findByMemberIdAndQuestionId(memberId, questionId)
                        .orElseGet(() -> noteRepository.save(new BookWrongNote(bookId, memberId, questionId)))
                        .supplement(text, now));
            }
            if (index == 0) {
                errors.add("supplements가 비어 있습니다");
            }
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("AI 보완 결과에 오류가 있습니다.", errors);
        }
        updates.forEach(Runnable::run);
        return new WrongNoteSupplementResultDTO(updates.size());
    }

    private Snapshot load(Long memberId, Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new NotFoundException("문제집을 찾을 수 없습니다."));
        if (subscriptionRepository.findByBookIdAndMemberId(bookId, memberId).isEmpty()) {
            throw new ForbiddenException("구독한 문제집에서만 오답 노트를 볼 수 있습니다.");
        }
        List<BookChapter> chapters = chapterRepository.findByBookIdOrderBySeq(bookId);
        List<BookQuestion> questions = questionRepository.findByBookIdOrderBySeq(bookId);
        Map<Long, BookChapter> chapterById = chapters.stream()
                .collect(Collectors.toMap(BookChapter::getId, Function.identity()));
        Map<Long, BookAnswer> answers = answerRepository
                .findByMemberIdAndQuestionIdIn(memberId, questions.stream().map(BookQuestion::getId).toList())
                .stream().collect(Collectors.toMap(BookAnswer::getQuestionId, Function.identity()));
        Map<Long, BookWrongNote> notes = noteRepository.findByMemberIdAndBookId(memberId, bookId).stream()
                .collect(Collectors.toMap(BookWrongNote::getQuestionId, Function.identity()));

        List<WrongNoteItemDTO> items = new ArrayList<>();
        for (BookQuestion q : questions) {
            BookAnswer answer = answers.get(q.getId());
            BookWrongNote note = notes.get(q.getId());
            boolean wrong = answer != null && Boolean.FALSE.equals(answer.getCorrect());
            boolean resolved = answer != null && Boolean.TRUE.equals(answer.getCorrect());
            // 틀린 문제, 또는 노트를 쓴 뒤 다시 풀어 맞힌 문제
            if (!wrong && !(resolved && note != null)) {
                continue;
            }
            BookChapter chapter = chapterById.get(q.getChapterId());
            boolean choice = q.getType() == QuestionType.CHOICE;
            items.add(new WrongNoteItemDTO(q.getId(), q.getSeq(), chapter == null ? null : chapter.getSeq(),
                    chapter == null ? null : chapter.getTitle(), q.getType().name(), q.getQuestion(),
                    choice ? q.options() : List.of(), answer.getChoiceNo(), answer.getAnswerText(),
                    choice ? q.getAnswerNo() : null, q.getModelAnswer(), choice ? List.of() : q.criteria(),
                    q.getExplanation(), answer.getScore(), answer.getFeedback(), resolved,
                    note == null ? null : note.getNote(), note == null ? null : note.getAiSupplement(),
                    note == null ? null : note.getAiSupplementedAt(), note == null || note.needsSupplement()));
        }
        List<BookMemoViewDTO> memos = BookMemoServiceImpl.views(chapters, questions,
                memoRepository.findByMemberIdAndBookIdOrderById(memberId, bookId));
        return new Snapshot(book, chapters, items, memos);
    }

    private static WrongNoteBookDTO toView(Snapshot s) {
        int wrong = (int) s.items().stream().filter(i -> !i.resolved()).count();
        int pending = (int) s.items().stream().filter(i -> !i.resolved() && i.needsSupplement()).count();
        return new WrongNoteBookDTO(s.book().getId(), s.book().getTitle(), wrong, pending, s.items(), s.memos());
    }

    // 프롬프트에 넣을 문제 한 개
    private static String describe(WrongNoteItemDTO i, List<BookMemoViewDTO> memos) {
        boolean choice = "CHOICE".equals(i.type());
        StringBuilder out = new StringBuilder("\n---\n\"questionId\": ").append(i.questionId()).append('\n');
        if (i.chapterSeq() != null) {
            out.append("위치: ").append(i.chapterSeq()).append("장 ").append(i.chapterTitle()).append(" / ");
        }
        out.append(i.questionSeq()).append("번 (").append(choice ? "객관식" : "서술형").append(")\n");
        out.append("문제: ").append(i.question()).append('\n');
        if (choice) {
            for (int n = 0; n < i.options().size(); n++) {
                out.append("  ").append(n + 1).append(") ").append(i.options().get(n)).append('\n');
            }
            out.append("내 답: ").append(i.myChoiceNo()).append("번\n");
            out.append("정답: ").append(i.answerNo()).append("번\n");
        } else {
            out.append("내 답: ").append(Objects.requireNonNullElse(i.myAnswerText(), "(없음)")).append('\n');
            if (i.modelAnswer() != null) {
                out.append("모범답안: ").append(i.modelAnswer()).append('\n');
            }
            if (!i.criteria().isEmpty()) {
                out.append("채점 기준: ").append(String.join(" / ", i.criteria())).append('\n');
            }
            if (i.score() != null) {
                out.append("점수: ").append(i.score()).append("점\n");
            }
        }
        if (i.explanation() != null) {
            out.append("해설: ").append(i.explanation()).append('\n');
        }
        if (i.feedback() != null) {
            out.append("채점 피드백: ").append(i.feedback()).append('\n');
        }
        out.append("내 오답 노트: ").append(i.note() == null ? "(아직 안 씀)" : i.note()).append('\n');
        List<BookMemoViewDTO> related = memos.stream()
                .filter(m -> i.questionId().equals(m.questionId())
                        || m.questionId() == null && m.chapterSeq() != null && m.chapterSeq().equals(i.chapterSeq()))
                .toList();
        for (BookMemoViewDTO m : related) {
            out.append("관련 메모: ").append(m.content());
            if (m.explanation() != null) {
                out.append(" (받은 설명: ").append(m.explanation()).append(')');
            }
            out.append('\n');
        }
        return out.toString();
    }

    // ```json 블록이 있으면 그 안을, 없으면 맨 바깥 { ... } 를 읽는다
    private JsonNode readSupplements(String rawText, List<String> errors) {
        String text = rawText == null ? "" : rawText.replace("\r\n", "\n");
        Matcher block = JSON_BLOCK.matcher(text);
        String body;
        if (block.find()) {
            body = block.group(1);
        } else {
            int start = text.indexOf('{');
            int end = text.lastIndexOf('}');
            if (start < 0 || end <= start) {
                errors.add("JSON을 찾을 수 없습니다. AI 답변의 ```json 블록을 그대로 붙여넣어 주세요");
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
        JsonNode supplements = root == null ? null : root.get("supplements");
        if (supplements == null || !supplements.isArray()) {
            errors.add("supplements 배열이 필요합니다");
            return null;
        }
        return supplements;
    }

    private static String loadTemplate() {
        try {
            return new ClassPathResource(TEMPLATE_PATH).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("오답 노트 프롬프트 파일을 읽을 수 없습니다.", e);
        }
    }
}
