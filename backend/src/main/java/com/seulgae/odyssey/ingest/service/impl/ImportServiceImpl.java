package com.seulgae.odyssey.ingest.service.impl;

import static com.seulgae.odyssey.ingest.service.impl.ImportValues.key;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.ingest.dto.ImportChangeDTO;
import com.seulgae.odyssey.ingest.dto.ImportPayloadDTO;
import com.seulgae.odyssey.ingest.dto.ImportPreviewDTO;
import com.seulgae.odyssey.ingest.dto.ImportResultDTO;
import com.seulgae.odyssey.ingest.dto.ImportRowDTO;
import com.seulgae.odyssey.ingest.dto.ImportTarget;
import com.seulgae.odyssey.ingest.dto.TodoImportItemDTO;
import com.seulgae.odyssey.ingest.entity.ImportHistory;
import com.seulgae.odyssey.ingest.repository.ImportHistoryRepository;
import com.seulgae.odyssey.ingest.service.ImportService;
import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.entity.TodoPriority;
import com.seulgae.odyssey.todo.repository.TodoRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 붙여넣기 서비스 구현 (할 일).
 * 같은 항목 판단 기준: 같은 title 의 "미완료" 할 일 (공백·대소문자 무시)
 * 같은 항목이 있으면 붙여넣은 값 중 null 이 아닌 값만 덮어쓴다. (UPDATE)
 *
 * @author seulgae
 * @version 1.3, 할 일만 남김 (학습·개발 과제·지원 현황 제거)
 * @see com.seulgae.odyssey.ingest.service.ImportService
 */
@Service
@Transactional(readOnly = true)
public class ImportServiceImpl implements ImportService {

    static final String TODO = "TODO";
    static final String CREATE = "CREATE";
    static final String UPDATE = "UPDATE";
    static final String UNCHANGED = "UNCHANGED";

    private final ImportPayloadParser parser;
    private final TodoRepository todoRepository;
    private final ImportHistoryRepository importHistoryRepository;
    private final String todoPrompt;

    public ImportServiceImpl(ImportPayloadParser parser, TodoRepository todoRepository,
                             ImportHistoryRepository importHistoryRepository) {
        this.parser = parser;
        this.todoRepository = todoRepository;
        this.importHistoryRepository = importHistoryRepository;
        this.todoPrompt = loadPrompt(ImportTarget.TODO.promptPath());
    }

    @Override
    public String aiPrompt(ImportTarget target) {
        return todoPrompt;
    }

    @Override
    public ImportPreviewDTO preview(Long memberId, ImportTarget target, String rawText) {
        return plan(memberId, target, parser.parse(rawText)).toPreview();
    }

    @Override
    @Transactional
    public ImportResultDTO apply(Long memberId, ImportTarget target, String rawText) {
        Plan plan = plan(memberId, target, parser.parse(rawText));
        if (!plan.errors.isEmpty()) {
            throw new InvalidRequestException("붙여넣은 내용에 오류가 있어 아무것도 저장하지 않았습니다.", plan.errors);
        }
        if (plan.count(CREATE) + plan.count(UPDATE) == 0) {
            throw new InvalidRequestException("저장할 변경 사항이 없습니다. (모두 기존 값과 같습니다)", List.of());
        }
        plan.steps.forEach(step -> step.action().run());
        ImportHistory history = importHistoryRepository.save(
                new ImportHistory(memberId, target, rawText, plan.count(CREATE), plan.count(UPDATE)));
        return new ImportResultDTO(history.getId(), plan.count(CREATE), plan.count(UPDATE));
    }

    private Plan plan(Long memberId, ImportTarget target, ImportPayloadDTO payload) {
        Plan plan = new Plan();
        if (payload.todosOrEmpty().isEmpty()) {
            plan.errors.add(target.jsonKey() + " 항목이 없습니다. "
                    + target.label() + " 전용 프롬프트로 받은 답변인지 확인해 주세요.");
        }
        planTodos(memberId, payload.todosOrEmpty(), plan);
        return plan;
    }

    // ---------------------------------------------------------------- 할 일

    private void planTodos(Long memberId, List<TodoImportItemDTO> items, Plan plan) {
        String rowType = TODO;
        Map<String, Todo> openByTitle = todoRepository.findAllForMember(memberId).stream()
                .filter(todo -> !todo.isCompleted())
                .collect(Collectors.toMap(todo -> key(todo.getTitle()), Function.identity(), (a, b) -> a));
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < items.size(); i++) {
            TodoImportItemDTO item = items.get(i);
            int errorsBefore = plan.errors.size();
            ImportValues v = new ImportValues("할 일 #" + (i + 1), plan.errors);
            String title = v.required("title", item.title(), 200);
            LocalDate dueDate = v.date("dueDate", item.dueDate());
            TodoPriority priority = v.priority(item.priority());
            String memo = v.text("memo", item.memo(), 2000);
            if (title != null && !seen.add(key(title))) {
                v.error("같은 title 이 두 번 나옵니다: " + title);
            }
            if (plan.errors.size() > errorsBefore) {
                continue;
            }

            Todo existing = openByTitle.get(key(title));
            LocalDate newDue = dueDate != null || existing == null ? dueDate : existing.getDueDate();
            if (existing == null) {
                boolean completed = Boolean.TRUE.equals(item.completed());
                plan.add(new ImportRowDTO(rowType, CREATE, title,
                        fields("title", title, "dueDate", dueDate, "priority", priority == null ? TodoPriority.MEDIUM : priority,
                                "completed", completed, "memo", memo), List.of()),
                        () -> {
                            Todo todo = new Todo(memberId, title, memo, dueDate, priority);
                            todo.changeCompleted(completed);
                            todoRepository.save(todo);
                        });
                continue;
            }

            TodoPriority newPriority = priority != null ? priority : existing.getPriority();
            String newMemo = memo != null ? memo : existing.getMemo();
            boolean newCompleted = item.completed() != null ? item.completed() : existing.isCompleted();
            List<ImportChangeDTO> changes = new ArrayList<>();
            diff(changes, "dueDate", existing.getDueDate(), newDue);
            diff(changes, "priority", existing.getPriority(), newPriority);
            diff(changes, "completed", existing.isCompleted(), newCompleted);
            diff(changes, "memo", existing.getMemo(), newMemo);
            plan.add(new ImportRowDTO(rowType, changes.isEmpty() ? UNCHANGED : UPDATE, existing.getTitle(),
                    fields("title", existing.getTitle(), "dueDate", newDue, "priority", newPriority,
                            "completed", newCompleted, "memo", newMemo), changes),
                    changes.isEmpty() ? null : () -> {
                        existing.update(existing.getTitle(), newMemo, newDue, newPriority);
                        existing.changeCompleted(newCompleted);
                    });
        }
    }

    // ---------------------------------------------------------------- 공통

    // 화면 표시용 값 목록. null 값은 뺀다. (key, value, key, value ...)
    private static Map<String, String> fields(Object... keyValues) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            if (keyValues[i + 1] != null) {
                map.put((String) keyValues[i], String.valueOf(keyValues[i + 1]));
            }
        }
        return map;
    }

    private static void diff(List<ImportChangeDTO> changes, String field, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            changes.add(new ImportChangeDTO(field, before == null ? null : String.valueOf(before),
                    after == null ? null : String.valueOf(after)));
        }
    }

    private static String loadPrompt(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("AI 프롬프트 파일을 읽을 수 없습니다.", e);
        }
    }

    // 미리보기 행 + (저장 시 실행할) 동작
    private record Step(ImportRowDTO row, Runnable action) {
    }

    private static final class Plan {
        private final List<Step> steps = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();

        void add(ImportRowDTO row, Runnable action) {
            steps.add(new Step(row, action == null ? () -> { } : action));
        }

        int count(String action) {
            return (int) steps.stream().filter(step -> step.row().action().equals(action)).count();
        }

        ImportPreviewDTO toPreview() {
            return new ImportPreviewDTO(steps.stream().map(Step::row).toList(), List.copyOf(errors),
                    count(CREATE), count(UPDATE));
        }
    }
}
