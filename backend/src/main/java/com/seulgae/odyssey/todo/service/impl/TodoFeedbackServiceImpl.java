package com.seulgae.odyssey.todo.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.todo.dto.TodoFeedbackPromptDTO;
import com.seulgae.odyssey.todo.dto.TodoFeedbackResultDTO;
import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.repository.TodoRepository;
import com.seulgae.odyssey.todo.service.TodoFeedbackService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 하루 회고 AI 피드백 서비스 구현.
 * "오늘" 은 한국 시간 기준이며, 완료한 날은 완료 처리 시각(completed_at)으로 정한다.
 *
 * @author seulgae
 * @version 1.0, 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.service.TodoFeedbackService
 */
@Service
@Transactional(readOnly = true)
public class TodoFeedbackServiceImpl implements TodoFeedbackService {

    private static final String TEMPLATE_PATH = "prompts/todo-feedback.md";
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final int MAX_FEEDBACK = 4000;
    private static final Pattern JSON_BLOCK = Pattern.compile("```(?:json)?\\s*\\n(.*?)\\n\\s*```", Pattern.DOTALL);

    private final TodoRepository todoRepository;
    private final JsonMapper json = JsonMapper.builder().build();
    private final String template;

    public TodoFeedbackServiceImpl(TodoRepository todoRepository) {
        this.todoRepository = todoRepository;
        this.template = loadTemplate();
    }

    @Override
    public TodoFeedbackPromptDTO prompt(Long memberId) {
        LocalDate today = LocalDate.now(SEOUL);
        List<Todo> all = todoRepository.findAllForMember(memberId);
        List<Todo> done = all.stream()
                .filter(t -> t.isCompleted() && t.getCompletedAt() != null
                        && t.getCompletedAt().atZoneSameInstant(SEOUL).toLocalDate().equals(today))
                .toList();
        List<Todo> held = all.stream().filter(t -> !t.isCompleted() && t.isHeld()).toList();
        if (done.isEmpty() && held.isEmpty()) {
            return new TodoFeedbackPromptDTO("", 0, 0);
        }

        StringBuilder doneItems = new StringBuilder();
        for (Todo t : done) {
            doneItems.append("\n---\n\"todoId\": ").append(t.getId()).append('\n')
                    .append("할 일: ").append(t.getTitle()).append('\n');
            appendCommon(doneItems, t);
            doneItems.append("완료 시각: ")
                    .append(t.getCompletedAt().atZoneSameInstant(SEOUL).format(TIME)).append('\n')
                    .append("완료 내용: ").append(t.getCompletionNote() == null ? "(적지 않음)" : t.getCompletionNote())
                    .append('\n');
        }
        StringBuilder heldItems = new StringBuilder();
        for (Todo t : held) {
            heldItems.append("\n---\n\"todoId\": ").append(t.getId()).append('\n')
                    .append("할 일: ").append(t.getTitle()).append('\n');
            appendCommon(heldItems, t);
            heldItems.append("보류 사유: ").append(t.getHoldReason()).append('\n');
        }
        String prompt = template.replace("{{TODAY}}", today.toString())
                .replace("{{DONE}}", done.isEmpty() ? "\n(오늘 완료한 할 일이 없다.)\n" : doneItems.toString())
                .replace("{{HELD}}", held.isEmpty() ? "\n(보류 중인 할 일이 없다.)\n" : heldItems.toString());
        return new TodoFeedbackPromptDTO(prompt, done.size(), held.size());
    }

    private static void appendCommon(StringBuilder out, Todo t) {
        if (t.getDueDate() != null) {
            out.append("마감일: ").append(t.getDueDate()).append('\n');
        }
        if (t.getMemo() != null && !t.getMemo().isBlank()) {
            out.append("메모: ").append(t.getMemo()).append('\n');
        }
    }

    @Override
    @Transactional
    public TodoFeedbackResultDTO apply(Long memberId, String rawText) {
        Map<Long, Todo> mine = todoRepository.findAllForMember(memberId).stream()
                .collect(Collectors.toMap(Todo::getId, Function.identity()));
        List<String> errors = new ArrayList<>();
        List<Runnable> updates = new ArrayList<>();
        JsonNode feedbacks = readFeedbacks(rawText, errors);
        if (feedbacks != null) {
            Set<Long> seen = new HashSet<>();
            OffsetDateTime now = OffsetDateTime.now();
            int index = 0;
            for (JsonNode item : feedbacks) {
                index++;
                String where = "피드백 #" + index;
                JsonNode id = item.get("todoId");
                if (id == null || !id.canConvertToLong()) {
                    errors.add(where + ": todoId가 필요합니다");
                    continue;
                }
                long todoId = id.asLong();
                Todo todo = mine.get(todoId);
                if (todo == null) {
                    errors.add(where + ": todoId " + todoId + "는 내 할 일이 아닙니다");
                    continue;
                }
                if (!seen.add(todoId)) {
                    errors.add(where + ": todoId " + todoId + "가 두 번 나옵니다");
                    continue;
                }
                JsonNode node = item.get("feedback");
                String text = node == null || node.isNull() ? null
                        : node.isString() ? node.asString().strip() : node.toString();
                if (text == null || text.isEmpty()) {
                    errors.add(where + ": feedback이 필요합니다");
                    continue;
                }
                if (text.length() > MAX_FEEDBACK) {
                    errors.add(where + ": feedback은 4000자 이하여야 합니다");
                    continue;
                }
                updates.add(() -> todo.saveAiFeedback(text, now));
            }
            if (index == 0) {
                errors.add("feedbacks가 비어 있습니다");
            }
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("AI 피드백 결과에 오류가 있습니다.", errors);
        }
        updates.forEach(Runnable::run);
        return new TodoFeedbackResultDTO(updates.size());
    }

    // ```json 블록이 있으면 그 안을, 없으면 맨 바깥 { ... } 를 읽는다
    private JsonNode readFeedbacks(String rawText, List<String> errors) {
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
        JsonNode feedbacks = root == null ? null : root.get("feedbacks");
        if (feedbacks == null || !feedbacks.isArray()) {
            errors.add("feedbacks 배열이 필요합니다");
            return null;
        }
        return feedbacks;
    }

    private static String loadTemplate() {
        try {
            return new ClassPathResource(TEMPLATE_PATH).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("피드백 프롬프트 파일을 읽을 수 없습니다.", e);
        }
    }
}
