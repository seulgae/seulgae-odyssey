package com.seulgae.odyssey.todo.controller;

import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.todo.dto.TodoBulkDeleteRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoCompletedRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoViewDTO;
import com.seulgae.odyssey.todo.dto.TodoRequestDTO;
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
 * @version 1.0, 할 일 선택 삭제 추가
 * @see com.seulgae.odyssey.todo.service.TodoService
 */
@RestController
@RequestMapping("/api/v1/todos")
public class TodoController {

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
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
