package com.seulgae.odyssey.todo.service;

import java.util.List;

import com.seulgae.odyssey.todo.dto.TodoRequestDTO;
import com.seulgae.odyssey.todo.dto.TodoViewDTO;

/**
 * 해야 할 일 서비스.
 * 모든 메서드는 memberId 범위 안에서만 동작한다.
 *
 * @author seulgae
 * @version 1.1, 보류·완료 내용
 * @see com.seulgae.odyssey.todo.service.impl.TodoServiceImpl
 */
public interface TodoService {

    /**
     * 로그인 회원의 할 일 목록을 조회한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 할 일 목록
     */
    List<TodoViewDTO> findAll(Long memberId);

    /**
     * 할 일을 추가한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param request (TodoRequestDTO) 할 일 내용
     * @return 추가된 할 일
     */
    TodoViewDTO create(Long memberId, TodoRequestDTO request);

    /**
     * 할 일을 수정한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param todoId (Long) 할 일 ID
     * @param request (TodoRequestDTO) 수정 내용
     * @return 수정된 할 일
     * @exception com.seulgae.odyssey.global.error.NotFoundException 할 일이 없거나 다른 회원의 것일 때
     */
    TodoViewDTO update(Long memberId, Long todoId, TodoRequestDTO request);

    /**
     * 완료 / 완료 취소.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param todoId (Long) 할 일 ID
     * @param completed (boolean) 완료 여부
     * @return 변경된 할 일
     * @exception com.seulgae.odyssey.global.error.NotFoundException 할 일이 없거나 다른 회원의 것일 때
     */
    TodoViewDTO changeCompleted(Long memberId, Long todoId, boolean completed);

    /**
     * 보류하거나 보류를 푼다. 보류할 때는 사유가 필요하다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param todoId (Long) 할 일 ID
     * @param held (boolean) 보류 여부
     * @param reason (String) 보류 사유
     * @return 변경된 할 일
     * @exception com.seulgae.odyssey.global.error.NotFoundException 할 일이 없거나 다른 회원의 것일 때
     * @exception IllegalArgumentException 사유가 없거나 완료한 할 일일 때
     */
    TodoViewDTO changeHold(Long memberId, Long todoId, boolean held, String reason);

    /**
     * 완료한 할 일의 완료 내용을 적는다. 비우면 지운다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param todoId (Long) 할 일 ID
     * @param note (String) 완료 내용
     * @return 변경된 할 일
     * @exception com.seulgae.odyssey.global.error.NotFoundException 할 일이 없거나 다른 회원의 것일 때
     * @exception IllegalArgumentException 완료하지 않은 할 일일 때
     */
    TodoViewDTO writeCompletionNote(Long memberId, Long todoId, String note);

    /**
     * 할 일을 삭제한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param todoId (Long) 할 일 ID
     * @exception com.seulgae.odyssey.global.error.NotFoundException 할 일이 없거나 다른 회원의 것일 때
     */
    void delete(Long memberId, Long todoId);

    /**
     * 회원이 선택한 할 일을 삭제한다.
     *
     * @param memberId 로그인 회원 ID
     * @param ids 삭제 대상 할 일 ID
     */
    void deleteSelected(Long memberId, List<Long> ids);
}
