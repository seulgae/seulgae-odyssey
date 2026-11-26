package com.seulgae.odyssey.todo.controller;

import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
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

@RestController
@RequestMapping("/api/v1/todos")
public class TodoController {

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    @GetMapping
    public List<TodoViewDTO> list(@AuthenticationPrincipal LoginMember me) {
        return todoService.findAll(me.memberId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TodoViewDTO create(@AuthenticationPrincipal LoginMember me, @Valid @RequestBody TodoRequestDTO request) {
        return todoService.create(me.memberId(), request);
    }

    @PutMapping("/{todoId}")
    public TodoViewDTO update(@AuthenticationPrincipal LoginMember me, @PathVariable Long todoId,
                           @Valid @RequestBody TodoRequestDTO request) {
        return todoService.update(me.memberId(), todoId, request);
    }

    @PatchMapping("/{todoId}/completed")
    public TodoViewDTO changeCompleted(@AuthenticationPrincipal LoginMember me, @PathVariable Long todoId,
                                    @Valid @RequestBody TodoCompletedRequestDTO request) {
        return todoService.changeCompleted(me.memberId(), todoId, request.completed());
    }

    @DeleteMapping("/{todoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LoginMember me, @PathVariable Long todoId) {
        todoService.delete(me.memberId(), todoId);
    }
}
