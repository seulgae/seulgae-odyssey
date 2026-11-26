package com.seulgae.odyssey.todo.entity;

/**
 * 할 일 중요도. DB 체크 제약(ck_odsy_todo_priority)과 값이 같아야 한다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see "tb_odsy_todo.priority"
 */
public enum TodoPriority {
    LOW, MEDIUM, HIGH
}
