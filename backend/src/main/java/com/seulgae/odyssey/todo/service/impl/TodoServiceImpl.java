package com.seulgae.odyssey.todo.service.impl;

import java.util.List;

import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.todo.dto.TodoRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoViewDTO;
import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.repository.TodoRepository;
import com.seulgae.odyssey.todo.service.TodoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 해야 할 일 서비스 구현.
 *
 * @author seulgae
 * @version 1.1, 보류·완료 내용
 * @see com.seulgae.odyssey.todo.service.TodoService
 */
@Service
@Transactional(readOnly = true)
public class TodoServiceImpl implements TodoService {

    private final TodoRepository todoRepository;

    public TodoServiceImpl(TodoRepository todoRepository) {
        this.todoRepository = todoRepository;
    }

    @Override
    public List<TodoViewDTO> findAll(Long memberId) {
        return todoRepository.findAllForMember(memberId).stream().map(TodoViewDTO::from).toList();
    }

    @Override
    @Transactional
    public TodoViewDTO create(Long memberId, TodoRequestDTO request) {
        Todo todo = new Todo(memberId, request.title().strip(), request.memo(), request.dueDate(),
                request.priority());
        return TodoViewDTO.from(todoRepository.save(todo));
    }

    @Override
    @Transactional
    public TodoViewDTO update(Long memberId, Long todoId, TodoRequestDTO request) {
        Todo todo = get(memberId, todoId);
        if (todo.getStartDate() != null && (request.dueDate() == null || request.dueDate().isBefore(todo.getStartDate()))) {
            throw new IllegalArgumentException("마감일은 개발 과제 시작일과 같거나 이후여야 합니다.");
        }
        todo.update(request.title().strip(), request.memo(), request.dueDate(), request.priority());
        return TodoViewDTO.from(todo);
    }

    @Override
    @Transactional
    public TodoViewDTO changeCompleted(Long memberId, Long todoId, boolean completed) {
        Todo todo = get(memberId, todoId);
        todo.changeCompleted(completed);
        return TodoViewDTO.from(todo);
    }

    @Override
    @Transactional
    public TodoViewDTO changeHold(Long memberId, Long todoId, boolean held, String reason) {
        Todo todo = get(memberId, todoId);
        if (held) {
            todo.hold(reason);
        } else {
            todo.releaseHold();
        }
        return TodoViewDTO.from(todo);
    }

    @Override
    @Transactional
    public TodoViewDTO writeCompletionNote(Long memberId, Long todoId, String note) {
        Todo todo = get(memberId, todoId);
        todo.writeCompletionNote(note);
        return TodoViewDTO.from(todo);
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long todoId) {
        todoRepository.delete(get(memberId, todoId));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void deleteSelected(Long memberId, List<Long> ids) {
        todoRepository.deleteSelectedForMember(memberId, ids);
    }

    private Todo get(Long memberId, Long todoId) {
        return todoRepository.findByIdAndMemberId(todoId, memberId)
                .orElseThrow(() -> new NotFoundException("할 일을 찾을 수 없습니다."));
    }
}
