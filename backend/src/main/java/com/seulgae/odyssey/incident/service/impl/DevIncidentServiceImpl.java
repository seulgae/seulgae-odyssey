package com.seulgae.odyssey.incident.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

import com.seulgae.odyssey.global.error.ConflictException;
import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.incident.dto.IncidentCreateRequestDTO;
import com.seulgae.odyssey.incident.dto.IncidentDetailDTO;
import com.seulgae.odyssey.incident.dto.IncidentMiscDTOs.PromptDTO;
import com.seulgae.odyssey.incident.dto.IncidentMiscDTOs.ReportRequestDTO;
import com.seulgae.odyssey.incident.dto.IncidentPromptRequestDTO;
import com.seulgae.odyssey.incident.entity.DevIncident;
import com.seulgae.odyssey.incident.entity.IncidentStage;
import com.seulgae.odyssey.incident.entity.IncidentTicket;
import com.seulgae.odyssey.incident.repository.DevIncidentRepository;
import com.seulgae.odyssey.incident.service.DevIncidentService;
import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.entity.TodoPriority;
import com.seulgae.odyssey.todo.repository.TodoRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 장애 과제 서비스 구현. "오늘" 은 한국 시간 기준이다.
 *
 * @author seulgae
 * @version 1.1, 과제 정의서 바탕 출제·연결
 * @see com.seulgae.odyssey.incident.service.DevIncidentService
 */
@Service
@Transactional(readOnly = true)
public class DevIncidentServiceImpl implements DevIncidentService {

    static final String TITLE_PREFIX = "[장애] ";
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter COMPACT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final int MAX_PAST = 30;

    private final DevIncidentRepository incidentRepository;
    private final TodoRepository todoRepository;
    private final DevIncidentParser parser;
    private final JsonMapper json = JsonMapper.builder().build();
    private final String createTemplate;
    private final String verifyTemplate;

    public DevIncidentServiceImpl(DevIncidentRepository incidentRepository, TodoRepository todoRepository,
                                  DevIncidentParser parser) {
        this.incidentRepository = incidentRepository;
        this.todoRepository = todoRepository;
        this.parser = parser;
        this.createTemplate = loadTemplate("prompts/incident-create.md");
        this.verifyTemplate = loadTemplate("prompts/incident-verify.md");
    }

    @Override
    public PromptDTO createPrompt(Long memberId, IncidentPromptRequestDTO request) {
        LocalDate today = LocalDate.now(SEOUL);
        List<String> past = incidentRepository.findTitlesByMemberId(memberId);
        String pastText = past.isEmpty() ? "(없음)"
                : past.stream().limit(MAX_PAST).map(t -> "\n  - " + t).collect(Collectors.joining());
        String focus = request.focus() == null || request.focus().isBlank() ? "(없음)" : request.focus().strip();
        String source = "(없음 — 장애 유형에 어울리는 기능을 자유롭게 고른다)";
        if (request.sourceTodoId() != null) {
            Todo assignment = sourceAssignment(memberId, request.sourceTodoId());
            source = "제목: " + assignment.getTitle() + "\n기간: "
                    + (assignment.getStartDate() == null ? "" : assignment.getStartDate() + " ~ ")
                    + (assignment.getDueDate() == null ? "미정" : assignment.getDueDate()) + "\n\n"
                    + (assignment.getMemo() == null || assignment.getMemo().isBlank() ? "(정의서 본문 없음)" : assignment.getMemo());
        }
        String prompt = createTemplate
                .replace("{{TODAY}}", today.toString())
                .replace("{{DATE}}", today.format(COMPACT))
                .replace("{{TYPE}}", request.type().label() + " — " + request.type().description())
                .replace("{{DIFFICULTY}}", request.difficulty().label())
                .replace("{{FOCUS}}", focus)
                .replace("{{PAST}}", pastText)
                .replace("{{SOURCE}}", source);
        return new PromptDTO(prompt);
    }

    @Override
    @Transactional
    public IncidentDetailDTO create(Long memberId, IncidentCreateRequestDTO request) {
        Long sourceTodoId = request.sourceTodoId() == null ? null
                : sourceAssignment(memberId, request.sourceTodoId()).getId();
        IncidentTicket ticket = parser.parseTicket(request.rawText());
        LocalDate today = LocalDate.now(SEOUL);
        String memo = "## 민원\n" + ticket.complaint() + "\n\n## 기능\n" + ticket.feature()
                + "\n\n## 처리 목표\n" + ticket.target() + "\n\n브랜치 `" + ticket.branch() + "` 에서 진행합니다.";
        Todo todo = new Todo(memberId, TITLE_PREFIX + ticket.title(), memo,
                today.plusDays(request.difficulty().days()), TodoPriority.HIGH);
        todo.markDevelopmentAssignment(today);
        todoRepository.save(todo);
        DevIncident incident = incidentRepository.save(new DevIncident(todo.getId(), memberId, request.type(),
                request.difficulty(), ticket, json.writeValueAsString(ticket.reproduce()),
                json.writeValueAsString(ticket.checklist()), sourceTodoId));
        return toDetail(incident);
    }

    @Override
    public IncidentDetailDTO byTodo(Long memberId, Long todoId) {
        return toDetail(incidentRepository.findByTodoIdAndMemberId(todoId, memberId)
                .orElseThrow(() -> new NotFoundException("장애 과제를 찾을 수 없습니다.")));
    }

    @Override
    public List<IncidentDetailDTO.Linked> bySource(Long memberId, Long sourceTodoId) {
        return incidentRepository.findBySourceTodoIdAndMemberIdOrderByIdDesc(sourceTodoId, memberId).stream()
                .map(i -> new IncidentDetailDTO.Linked(i.getId(), i.getTodoId(), i.getTitle(), i.getType().label(),
                        i.getDifficulty().label(), i.getStage().name(), i.getVerdict()))
                .toList();
    }

    @Override
    @Transactional
    public IncidentDetailDTO moveStage(Long memberId, Long incidentId, IncidentStage stage) {
        DevIncident incident = find(memberId, incidentId);
        try {
            incident.moveTo(stage);
        } catch (IllegalArgumentException e) {
            throw new InvalidRequestException(e.getMessage(), List.of("완료 단계는 검증 결과가 PASS 일 때 자동으로 됩니다"));
        }
        return toDetail(incident);
    }

    @Override
    @Transactional
    public IncidentDetailDTO writeReport(Long memberId, Long incidentId, ReportRequestDTO report) {
        DevIncident incident = find(memberId, incidentId);
        incident.writeReport(report.symptom(), report.cause(), report.fix(), report.measure());
        return toDetail(incident);
    }

    @Override
    @Transactional
    public IncidentDetailDTO openHint(Long memberId, Long incidentId) {
        DevIncident incident = find(memberId, incidentId);
        try {
            incident.openHint();
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
        return toDetail(incident);
    }

    @Override
    public PromptDTO verifyPrompt(Long memberId, Long incidentId) {
        DevIncident i = find(memberId, incidentId);
        String ticket = "제목: " + i.getTitle() + "\n"
                + "유형·난이도: " + i.getType().label() + " · " + i.getDifficulty().label() + "\n"
                + "민원: " + i.getComplaint() + "\n"
                + "기능: " + i.getFeature() + "\n"
                + "재현 순서:\n" + bullets(readList(i.getReproduceJson())) + "\n"
                + "데이터 준비: " + i.getDataSetup() + "\n"
                + "처리 목표: " + i.getTarget() + "\n"
                + "확인 항목:\n" + bullets(readList(i.getChecklistJson())) + "\n"
                + "증상 테스트: " + i.getSymptomTest();
        String report = "현상: " + orBlank(i.getReportSymptom()) + "\n"
                + "원인: " + orBlank(i.getReportCause()) + "\n"
                + "조치: " + orBlank(i.getReportFix()) + "\n"
                + "전후 수치: " + orBlank(i.getReportMeasure());
        String sealed = Base64.getEncoder().encodeToString(i.getAnswerJson().getBytes(StandardCharsets.UTF_8));
        String prompt = verifyTemplate
                .replace("{{TODAY}}", LocalDate.now(SEOUL).toString())
                .replace("{{TICKET}}", ticket)
                .replace("{{SEALED}}", sealed)
                .replace("{{REPORT}}", report)
                .replace("{{BRANCH}}", i.getBranch())
                .replace("{{COMMIT}}", i.getCommitHash());
        return new PromptDTO(prompt);
    }

    @Override
    @Transactional
    public IncidentDetailDTO applyVerification(Long memberId, Long incidentId, String rawText) {
        DevIncident incident = find(memberId, incidentId);
        DevIncidentParser.Verification result = parser.parseVerification(rawText);
        incident.recordVerification(result.passed(), result.resultJson(), OffsetDateTime.now());
        if (result.passed()) {
            todoRepository.findByIdAndMemberId(incident.getTodoId(), memberId)
                    .filter(todo -> !todo.isCompleted())
                    .ifPresent(todo -> todo.changeCompleted(true));
        }
        return toDetail(incident);
    }

    // 바탕으로 삼을 내 개발 과제 (장애 과제 자체는 바탕이 될 수 없다)
    private Todo sourceAssignment(Long memberId, Long todoId) {
        Todo todo = todoRepository.findByIdAndMemberId(todoId, memberId)
                .filter(Todo::isDevelopmentAssignment)
                .orElseThrow(() -> new NotFoundException("바탕으로 삼을 개발 과제를 찾을 수 없습니다."));
        if (incidentRepository.findByTodoIdAndMemberId(todoId, memberId).isPresent()) {
            throw new InvalidRequestException("장애 과제는 바탕이 될 수 없습니다.",
                    List.of("일반 개발 과제의 상세에서 장애 과제를 만들어 주세요"));
        }
        return todo;
    }

    private DevIncident find(Long memberId, Long incidentId) {
        return incidentRepository.findByIdAndMemberId(incidentId, memberId)
                .orElseThrow(() -> new NotFoundException("장애 과제를 찾을 수 없습니다."));
    }

    private IncidentDetailDTO toDetail(DevIncident i) {
        JsonNode answer = json.readTree(i.getAnswerJson());
        List<String> hints = new ArrayList<>();
        JsonNode hintNodes = answer.get("hints");
        for (int n = 0; n < i.getHintsOpened() && hintNodes != null && n < hintNodes.size(); n++) {
            hints.add(hintNodes.get(n).asString());
        }
        IncidentDetailDTO.Report report = new IncidentDetailDTO.Report(i.getReportSymptom(), i.getReportCause(),
                i.getReportFix(), i.getReportMeasure());
        String sourceTitle = i.getSourceTodoId() == null ? null
                : todoRepository.findByIdAndMemberId(i.getSourceTodoId(), i.getMemberId()).map(Todo::getTitle).orElse(null);
        return new IncidentDetailDTO(i.getId(), i.getTodoId(), i.getSourceTodoId(), sourceTitle,
                i.getType().name(), i.getType().label(),
                i.getDifficulty().name(), i.getDifficulty().label(), i.getTitle(), i.getBranch(), i.getCommitHash(),
                i.getComplaint(), i.getFeature(), readList(i.getReproduceJson()), i.getDataSetup(), i.getTarget(),
                readList(i.getChecklistJson()), i.getSymptomTest(), i.getStage().name(), hints, DevIncident.MAX_HINTS,
                report, verification(i.getVerification()), i.getVerifiedAt(),
                i.getStage() == IncidentStage.DONE ? answer(answer) : null);
    }

    private IncidentDetailDTO.Verification verification(String resultJson) {
        if (resultJson == null) {
            return null;
        }
        JsonNode v = json.readTree(resultJson);
        List<IncidentDetailDTO.Check> checks = new ArrayList<>();
        for (JsonNode c : v.get("checks")) {
            checks.add(new IncidentDetailDTO.Check(str(c, "item"), c.get("passed").asBoolean(), str(c, "evidence")));
        }
        return new IncidentDetailDTO.Verification(str(v, "verdict"), str(v, "summary"), checks, str(v, "before"),
                str(v, "after"), str(v, "review"), str(v, "nextStudy"));
    }

    private static IncidentDetailDTO.Answer answer(JsonNode a) {
        List<IncidentDetailDTO.RootCause> causes = new ArrayList<>();
        for (JsonNode c : a.get("rootCauses")) {
            causes.add(new IncidentDetailDTO.RootCause(str(c, "location"), str(c, "cause"), str(c, "howToFind")));
        }
        List<String> acceptance = new ArrayList<>();
        a.get("acceptance").forEach(n -> acceptance.add(n.asString()));
        return new IncidentDetailDTO.Answer(causes, str(a, "fixDirection"), acceptance, str(a, "learning"),
                str(a, "interviewPoint"));
    }

    private static String str(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.isString() ? value.asString() : value.toString();
    }

    private List<String> readList(String arrayJson) {
        List<String> items = new ArrayList<>();
        json.readTree(arrayJson).forEach(n -> items.add(n.asString()));
        return items;
    }

    private static String bullets(List<String> items) {
        return items.stream().map(s -> "- " + s).collect(Collectors.joining("\n"));
    }

    private static String orBlank(String value) {
        return value == null ? "(아직 쓰지 않았다)" : value;
    }

    private static String loadTemplate(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("장애 과제 프롬프트 파일을 읽을 수 없습니다: " + path, e);
        }
    }
}
