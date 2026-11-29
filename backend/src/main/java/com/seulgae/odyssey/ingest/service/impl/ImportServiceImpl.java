package com.seulgae.odyssey.ingest.service.impl;

import static com.seulgae.odyssey.ingest.service.impl.ImportValues.key;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.seulgae.odyssey.book.service.BookSubscriptionService;
import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.ingest.dto.ImportChangeDTO;
import com.seulgae.odyssey.ingest.dto.ImportPayloadDTO;
import com.seulgae.odyssey.ingest.dto.ImportPreviewDTO;
import com.seulgae.odyssey.ingest.dto.ImportResultDTO;
import com.seulgae.odyssey.ingest.dto.ImportRowDTO;
import com.seulgae.odyssey.ingest.dto.ImportTarget;
import com.seulgae.odyssey.ingest.dto.JobImportItemDTO;
import com.seulgae.odyssey.ingest.dto.StudyImportItemDTO;
import com.seulgae.odyssey.ingest.dto.TodoImportItemDTO;
import com.seulgae.odyssey.ingest.entity.ImportHistory;
import com.seulgae.odyssey.ingest.repository.ImportHistoryRepository;
import com.seulgae.odyssey.ingest.service.ImportService;
import com.seulgae.odyssey.job.entity.JobApplication;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.job.repository.JobApplicationRepository;
import com.seulgae.odyssey.study.entity.Study;
import com.seulgae.odyssey.study.repository.StudyRepository;
import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.entity.TodoPriority;
import com.seulgae.odyssey.todo.repository.TodoRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 붙여넣기 서비스 구현.
 * 같은 항목 판단 기준 (공백·대소문자 무시)
 * - 할 일: 같은 title 의 "미완료" 할 일
 * - 학습: 같은 title
 * - 지원 현황: 같은 companyName (+ positionTitle 이 있으면 같은 포지션)
 * 같은 항목이 있으면 붙여넣은 값 중 null 이 아닌 값만 덮어쓴다. (UPDATE)
 *
 * @author seulgae
 * @version 1.2, 문제집 구독 학습은 가져오기에서 제외
 * @see com.seulgae.odyssey.ingest.service.ImportService
 */
@Service
@Transactional(readOnly = true)
public class ImportServiceImpl implements ImportService {

    static final String TODO = "TODO";
    static final String STUDY = "STUDY";
    static final String JOB = "JOB_APPLICATION";
    static final String CREATE = "CREATE";
    static final String UPDATE = "UPDATE";
    static final String UNCHANGED = "UNCHANGED";
    static final String SKIPPED = "SKIPPED";

    private final ImportPayloadParser parser;
    private final TodoRepository todoRepository;
    private final StudyRepository studyRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final ImportHistoryRepository importHistoryRepository;
    private final BookSubscriptionService bookSubscriptionService;
    private final Map<ImportTarget, String> prompts = new EnumMap<>(ImportTarget.class);

    public ImportServiceImpl(ImportPayloadParser parser, TodoRepository todoRepository,
                             StudyRepository studyRepository, JobApplicationRepository jobApplicationRepository,
                             ImportHistoryRepository importHistoryRepository,
                             BookSubscriptionService bookSubscriptionService) {
        this.parser = parser;
        this.todoRepository = todoRepository;
        this.studyRepository = studyRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.importHistoryRepository = importHistoryRepository;
        this.bookSubscriptionService = bookSubscriptionService;
        for (ImportTarget target : ImportTarget.values()) {
            prompts.put(target, loadPrompt(target.promptPath()));
        }
    }

    @Override
    public String chatGptPrompt(ImportTarget target) {
        return prompts.get(target);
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

    // 화면(target)의 항목만 계획한다. 다른 항목이 섞여 있으면 오류로 알린다. (엉뚱한 화면에 저장 방지)
    private Plan plan(Long memberId, ImportTarget target, ImportPayloadDTO payload) {
        Plan plan = new Plan();
        Map<ImportTarget, Integer> sizes = new EnumMap<>(ImportTarget.class);
        sizes.put(target == ImportTarget.DEVELOPMENT ? ImportTarget.DEVELOPMENT : ImportTarget.TODO,
                payload.todosOrEmpty().size());
        sizes.put(ImportTarget.STUDY, payload.studiesOrEmpty().size());
        sizes.put(ImportTarget.JOB_APPLICATION, payload.jobApplicationsOrEmpty().size());
        sizes.forEach((other, size) -> {
            if (other != target && size > 0) {
                plan.errors.add("이 화면에서는 " + target.label() + "만 등록할 수 있습니다. "
                        + other.jsonKey() + " " + size + "건은 " + other.label() + " 화면에서 붙여넣어 주세요.");
            }
        });
        if (sizes.get(target) == 0) {
            plan.errors.add(target.jsonKey() + " 항목이 없습니다. "
                    + target.label() + " 전용 프롬프트로 받은 답변인지 확인해 주세요.");
        }
        switch (target) {
            case TODO, DEVELOPMENT -> planTodos(memberId, payload.todosOrEmpty(), plan, target == ImportTarget.DEVELOPMENT);
            case STUDY -> planStudies(memberId, payload.studiesOrEmpty(), plan);
            case JOB_APPLICATION -> planJobs(memberId, payload.jobApplicationsOrEmpty(), plan);
        }
        return plan;
    }

    // ---------------------------------------------------------------- 할 일

    private void planTodos(Long memberId, List<TodoImportItemDTO> items, Plan plan, boolean development) {
        String rowType = development ? ImportTarget.DEVELOPMENT.name() : TODO;
        Map<String, Todo> openByTitle = todoRepository.findAllForMember(memberId).stream()
                .filter(todo -> !todo.isCompleted() && todo.isDevelopmentAssignment() == development)
                .collect(Collectors.toMap(todo -> key(todo.getTitle()), Function.identity(), (a, b) -> a));
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < items.size(); i++) {
            TodoImportItemDTO item = items.get(i);
            int errorsBefore = plan.errors.size();
            ImportValues v = new ImportValues("할 일 #" + (i + 1), plan.errors);
            String title = v.required("title", item.title(), 200);
            LocalDate dueDate = v.date("dueDate", item.dueDate());
            LocalDate startDate = development ? v.date("startDate", item.startDate()) : null;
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
            LocalDate newStart = startDate != null || existing == null ? startDate : existing.getStartDate();
            if (newStart != null && (newDue == null || newStart.isAfter(newDue))) {
                v.error("시작일과 마감일을 확인해 주세요. 시작일은 마감일보다 늦을 수 없습니다.");
                continue;
            }
            if (existing == null) {
                boolean completed = Boolean.TRUE.equals(item.completed());
                plan.add(new ImportRowDTO(rowType, CREATE, title,
                        fields("title", title, "startDate", startDate, "dueDate", dueDate, "priority", priority == null ? TodoPriority.MEDIUM : priority,
                                "completed", completed, "memo", memo), List.of()),
                        () -> {
                            Todo todo = new Todo(memberId, title, memo, dueDate, priority);
                            if (development) todo.markDevelopmentAssignment(startDate);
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
            diff(changes, "startDate", existing.getStartDate(), newStart);
            diff(changes, "priority", existing.getPriority(), newPriority);
            diff(changes, "completed", existing.isCompleted(), newCompleted);
            diff(changes, "memo", existing.getMemo(), newMemo);
            plan.add(new ImportRowDTO(rowType, changes.isEmpty() ? UNCHANGED : UPDATE, existing.getTitle(),
                    fields("title", existing.getTitle(), "startDate", newStart, "dueDate", newDue, "priority", newPriority,
                            "completed", newCompleted, "memo", newMemo), changes),
                    changes.isEmpty() ? null : () -> {
                        existing.update(existing.getTitle(), newMemo, newDue, newPriority);
                        if (development) existing.markDevelopmentAssignment(newStart);
                        existing.changeCompleted(newCompleted);
                    });
        }
    }

    // ---------------------------------------------------------------- 학습 진도

    private void planStudies(Long memberId, List<StudyImportItemDTO> items, Plan plan) {
        Map<String, Study> byTitle = studyRepository.findByMemberIdOrderByUpdatedAtDesc(memberId).stream()
                .collect(Collectors.toMap(study -> key(study.getTitle()), Function.identity(), (a, b) -> a));
        Set<Long> linkedToBook = bookSubscriptionService.bookIdsByStudy(memberId).keySet();
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < items.size(); i++) {
            StudyImportItemDTO item = items.get(i);
            int errorsBefore = plan.errors.size();
            ImportValues v = new ImportValues("학습 #" + (i + 1), plan.errors);
            String title = v.required("title", item.title(), 200);
            String category = v.text("category", item.category(), 50);
            String unit = v.text("unit", item.unit(), 20);
            LocalDate startDate = v.date("startDate", item.startDate());
            LocalDate targetDate = v.date("targetDate", item.targetDate());
            String memo = v.text("memo", item.memo(), 2000);
            if (title != null && !seen.add(key(title))) {
                v.error("같은 title 이 두 번 나옵니다: " + title);
            }
            Study existing = title == null ? null : byTitle.get(key(title));
            if (existing != null && linkedToBook.contains(existing.getId())) {
                // 문제집 구독 항목은 진도가 제출 기록으로 정해지므로 가져오기로 바꾸지 않는다
                plan.add(new ImportRowDTO(STUDY, SKIPPED, existing.getTitle(),
                        fields("title", existing.getTitle(),
                                "memo", "문제집 구독 항목이라 제외했습니다. 진도는 문제를 풀면 자동으로 바뀝니다."),
                        List.of()), null);
                continue;
            }

            Integer total = item.totalAmount() != null ? item.totalAmount()
                    : existing != null ? Integer.valueOf(existing.getTotalAmount()) : null;
            Integer current = item.currentAmount() != null ? item.currentAmount()
                    : existing != null ? Integer.valueOf(existing.getCurrentAmount()) : Integer.valueOf(0);
            if (total == null) {
                v.error("새 학습은 totalAmount(전체 분량)가 필요합니다.");
            } else if (total < 1) {
                v.error("totalAmount 는 1 이상이어야 합니다.");
            } else if (current < 0 || current > total) {
                v.error("currentAmount 는 0 ~ " + total + " 사이여야 합니다. (현재 " + current + ")");
            }
            if (plan.errors.size() > errorsBefore) {
                continue;
            }

            if (existing == null) {
                String newUnit = unit == null ? "강" : unit;
                plan.add(new ImportRowDTO(STUDY, CREATE, title,
                        fields("title", title, "category", category, "unit", newUnit, "totalAmount", total,
                                "currentAmount", current, "progressPercent", percent(current, total),
                                "startDate", startDate, "targetDate", targetDate, "memo", memo), List.of()),
                        () -> studyRepository.save(new Study(memberId, title, category, newUnit, total, current,
                                startDate, targetDate, memo)));
                continue;
            }

            String newCategory = category != null ? category : existing.getCategory();
            String newUnit = unit != null ? unit : existing.getUnit();
            LocalDate newStart = startDate != null ? startDate : existing.getStartDate();
            LocalDate newTarget = targetDate != null ? targetDate : existing.getTargetDate();
            String newMemo = memo != null ? memo : existing.getMemo();
            List<ImportChangeDTO> changes = new ArrayList<>();
            diff(changes, "category", existing.getCategory(), newCategory);
            diff(changes, "unit", existing.getUnit(), newUnit);
            diff(changes, "totalAmount", existing.getTotalAmount(), total);
            diff(changes, "currentAmount", existing.getCurrentAmount(), current);
            diff(changes, "startDate", existing.getStartDate(), newStart);
            diff(changes, "targetDate", existing.getTargetDate(), newTarget);
            diff(changes, "memo", existing.getMemo(), newMemo);
            plan.add(new ImportRowDTO(STUDY, changes.isEmpty() ? UNCHANGED : UPDATE, existing.getTitle(),
                    fields("title", existing.getTitle(), "category", newCategory, "unit", newUnit,
                            "totalAmount", total, "currentAmount", current, "progressPercent", percent(current, total),
                            "startDate", newStart, "targetDate", newTarget, "memo", newMemo), changes),
                    changes.isEmpty() ? null : () -> existing.update(existing.getTitle(), newCategory, newUnit, total,
                            current, newStart, newTarget, newMemo));
        }
    }

    // ---------------------------------------------------------------- 회사 지원 현황

    private void planJobs(Long memberId, List<JobImportItemDTO> items, Plan plan) {
        List<JobApplication> all = jobApplicationRepository.findByMemberIdOrderByUpdatedAtDesc(memberId);
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < items.size(); i++) {
            JobImportItemDTO item = items.get(i);
            int errorsBefore = plan.errors.size();
            ImportValues v = new ImportValues("지원 현황 #" + (i + 1), plan.errors);
            String company = v.required("companyName", item.companyName(), 100);
            String position = v.text("positionTitle", item.positionTitle(), 100);
            JobApplicationStatus status = v.status(item.status());
            String channel = v.text("channel", item.channel(), 50);
            String url = v.url("postingUrl", item.postingUrl());
            LocalDate appliedDate = v.date("appliedDate", item.appliedDate());
            LocalDate deadlineDate = v.date("deadlineDate", item.deadlineDate());
            String memo = v.text("memo", item.memo(), 2000);
            if (company != null && !seen.add(key(company) + "|" + key(position))) {
                v.error("같은 회사·포지션이 두 번 나옵니다: " + company);
            }

            JobApplication existing = null;
            if (company != null) {
                List<JobApplication> candidates = all.stream()
                        .filter(job -> key(job.getCompanyName()).equals(key(company)))
                        .filter(job -> position == null || key(job.getPositionTitle()).equals(key(position)))
                        .toList();
                if (candidates.size() > 1) {
                    v.error("'" + company + "' 지원 내역이 여러 개라 어느 것인지 알 수 없습니다. positionTitle 을 함께 적어 주세요.");
                } else if (candidates.size() == 1) {
                    existing = candidates.get(0);
                }
            }
            if (plan.errors.size() > errorsBefore) {
                continue;
            }

            if (existing == null) {
                JobApplicationStatus newStatus = status == null ? JobApplicationStatus.INTERESTED : status;
                plan.add(new ImportRowDTO(JOB, CREATE, company,
                        fields("companyName", company, "positionTitle", position, "status", newStatus,
                                "channel", channel, "postingUrl", url, "appliedDate", appliedDate,
                                "deadlineDate", deadlineDate, "memo", memo), List.of()),
                        () -> jobApplicationRepository.save(new JobApplication(memberId, company, position, newStatus,
                                channel, url, appliedDate, deadlineDate, memo)));
                continue;
            }

            JobApplication job = existing;
            String newPosition = position != null ? position : job.getPositionTitle();
            JobApplicationStatus newStatus = status != null ? status : job.getStatus();
            String newChannel = channel != null ? channel : job.getChannel();
            String newUrl = url != null ? url : job.getPostingUrl();
            LocalDate newApplied = appliedDate != null ? appliedDate : job.getAppliedDate();
            LocalDate newDeadline = deadlineDate != null ? deadlineDate : job.getDeadlineDate();
            String newMemo = memo != null ? memo : job.getMemo();
            List<ImportChangeDTO> changes = new ArrayList<>();
            diff(changes, "positionTitle", job.getPositionTitle(), newPosition);
            diff(changes, "status", job.getStatus(), newStatus);
            diff(changes, "channel", job.getChannel(), newChannel);
            diff(changes, "postingUrl", job.getPostingUrl(), newUrl);
            diff(changes, "appliedDate", job.getAppliedDate(), newApplied);
            diff(changes, "deadlineDate", job.getDeadlineDate(), newDeadline);
            diff(changes, "memo", job.getMemo(), newMemo);
            plan.add(new ImportRowDTO(JOB, changes.isEmpty() ? UNCHANGED : UPDATE, job.getCompanyName(),
                    fields("companyName", job.getCompanyName(), "positionTitle", newPosition, "status", newStatus,
                            "channel", newChannel, "postingUrl", newUrl, "appliedDate", newApplied,
                            "deadlineDate", newDeadline, "memo", newMemo), changes),
                    changes.isEmpty() ? null : () -> job.update(job.getCompanyName(), newPosition, newStatus, newChannel,
                            newUrl, newApplied, newDeadline, newMemo));
        }
    }

    // ---------------------------------------------------------------- 공통

    private static int percent(int current, int total) {
        return (int) ((long) current * 100 / total);
    }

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
            throw new UncheckedIOException("ChatGPT 프롬프트 파일을 읽을 수 없습니다.", e);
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
