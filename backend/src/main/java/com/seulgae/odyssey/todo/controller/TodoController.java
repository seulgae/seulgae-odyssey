package com.seulgae.odyssey.todo.controller;

import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.todo.dto.TodoBulkDeleteRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoCompletedRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoFeedbackPromptDTO;
import com.seulgae.odyssey.todo.dto.TodoFeedbackRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoFeedbackResultDTO;
import com.seulgae.odyssey.todo.dto.TodoHoldRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoNoteRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoViewDTO;
import com.seulgae.odyssey.todo.dto.TodoRequestDTO;
import com.seulgae.odyssey.todo.service.TodoFeedbackService;
import com.seulgae.odyssey.todo.service.TodoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 해야 할 일 API. 로그인 회원의 할 일만 다룬다.
 *
 * @author seulgae
 * @version 1.1, 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.service.TodoService
 */
@RestController
@RequestMapping("/api/v1/todos")
public class TodoController {

    private final TodoService todoService;
    private final TodoFeedbackService feedbackService;

    public TodoController(TodoService todoService, TodoFeedbackService feedbackService) {
        this.todoService = todoService;
        this.feedbackService = feedbackService;
    }

    /**
     * GET /api/v1/todos — 할 일 목록 (미완료 → 마감일 빠른 순).
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @return 할 일 목록
     */
    @GetMapping
    public List<TodoViewDTO> list(@AuthenticationPrincipal LoginMember me) {
        return todoService.findAll(me.memberId());
    }

    /**
     * POST /api/v1/todos — 할 일을 추가한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param request (TodoRequestDTO) 할 일 내용
     * @return 201 + 추가된 할 일
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TodoViewDTO create(@AuthenticationPrincipal LoginMember me, @Valid @RequestBody TodoRequestDTO request) {
        return todoService.create(me.memberId(), request);
    }

    /**
     * PUT /api/v1/todos/{todoId} — 할 일을 수정한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param todoId (Long) 할 일 ID
     * @param request (TodoRequestDTO) 수정 내용
     * @return 수정된 할 일
     */
    @PutMapping("/{todoId}")
    public TodoViewDTO update(@AuthenticationPrincipal LoginMember me, @PathVariable Long todoId,
                           @Valid @RequestBody TodoRequestDTO request) {
        return todoService.update(me.memberId(), todoId, request);
    }

    /**
     * PATCH /api/v1/todos/{todoId}/completed — 완료 / 완료 취소.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param todoId (Long) 할 일 ID
     * @param request (TodoCompletedRequestDTO) 완료 여부
     * @return 변경된 할 일
     */
    @PatchMapping("/{todoId}/completed")
    public TodoViewDTO changeCompleted(@AuthenticationPrincipal LoginMember me, @PathVariable Long todoId,
                                    @Valid @RequestBody TodoCompletedRequestDTO request) {
        return todoService.changeCompleted(me.memberId(), todoId, request.completed());
    }

    /**
     * PATCH /api/v1/todos/{todoId}/hold — 보류 (사유 필수) / 보류 해제.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param todoId (Long) 할 일 ID
     * @param request (TodoHoldRequestDTO) 보류 여부와 사유
     * @return 변경된 할 일
     */
    @PatchMapping("/{todoId}/hold")
    public TodoViewDTO changeHold(@AuthenticationPrincipal LoginMember me, @PathVariable Long todoId,
                                  @Valid @RequestBody TodoHoldRequestDTO request) {
        return todoService.changeHold(me.memberId(), todoId, request.held(), request.reason());
    }

    /**
     * PUT /api/v1/todos/{todoId}/completion-note — 완료 내용 (완료한 할 일만, 비우면 삭제).
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param todoId (Long) 할 일 ID
     * @param request (TodoNoteRequestDTO) 완료 내용
     * @return 변경된 할 일
     */
    @PutMapping("/{todoId}/completion-note")
    public TodoViewDTO writeCompletionNote(@AuthenticationPrincipal LoginMember me, @PathVariable Long todoId,
                                           @Valid @RequestBody TodoNoteRequestDTO request) {
        return todoService.writeCompletionNote(me.memberId(), todoId, request.note());
    }

    /**
     * GET /api/v1/todos/feedback-prompt — 오늘 완료한 일·보류 중인 일로 만든 AI 피드백 프롬프트.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @return 프롬프트와 건수
     */
    @GetMapping("/feedback-prompt")
    public TodoFeedbackPromptDTO feedbackPrompt(@AuthenticationPrincipal LoginMember me) {
        return feedbackService.prompt(me.memberId());
    }

    /**
     * POST /api/v1/todos/feedback — AI 피드백 결과를 할 일마다 저장한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param request (TodoFeedbackRequestDTO) AI 답변 원문
     * @return 저장한 수
     */
    @PostMapping("/feedback")
    public TodoFeedbackResultDTO applyFeedback(@AuthenticationPrincipal LoginMember me,
                                               @Valid @RequestBody TodoFeedbackRequestDTO request) {
        return feedbackService.apply(me.memberId(), request.rawText());
    }

    /**
     * 로그인 회원이 선택한 할 일을 일괄 삭제한다.
     *
     * @param me 로그인 회원
     * @param request 삭제 대상으로 선택한 ID
     */
    @PostMapping("/bulk-delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSelected(@AuthenticationPrincipal LoginMember me,
                               @Valid @RequestBody TodoBulkDeleteRequestDTO request) {
        todoService.deleteSelected(me.memberId(), request.ids());
    }

    /**
     * DELETE /api/v1/todos/{todoId} — 할 일을 삭제한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param todoId (Long) 할 일 ID
     */
    @DeleteMapping("/{todoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LoginMember me, @PathVariable Long todoId) {
        todoService.delete(me.memberId(), todoId);
    }
}
