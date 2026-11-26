package com.seulgae.odyssey.todo.service;

import java.util.List;

import com.seulgae.odyssey.todo.dto.TodoRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoViewDTO;

/** 모든 메서드는 memberId 범위 안에서만 동작한다. 남의 항목이면 NotFoundException */
public interface TodoService {

    List<TodoViewDTO> findAll(Long memberId);

    TodoViewDTO create(Long memberId, TodoRequestDTO request);

    TodoViewDTO update(Long memberId, Long todoId, TodoRequestDTO request);

    TodoViewDTO changeCompleted(Long memberId, Long todoId, boolean completed);

    void delete(Long memberId, Long todoId);
}
