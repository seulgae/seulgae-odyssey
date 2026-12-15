package com.seulgae.odyssey.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.entity.TodoPriority;
import org.junit.jupiter.api.Test;

/**
 * 엔티티에 들어 있는 규칙만 검증하는 순수 단위 테스트 (Spring 없이 실행).
 *
 * @author seulgae
 * @version 1.1, 할 일만 남김
 * @see com.seulgae.odyssey.todo.entity.Todo
 */
class DomainRuleTest {

    @Test
    void todoCompletionRecordsAndClearsTime() {
        Todo todo = new Todo(1L, "이력서 수정", null, null, null);
        assertThat(todo.getPriority()).isEqualTo(TodoPriority.MEDIUM);

        todo.changeCompleted(true);
        assertThat(todo.isCompleted()).isTrue();
        assertThat(todo.getCompletedAt()).isNotNull();

        todo.changeCompleted(false);
        assertThat(todo.getCompletedAt()).isNull();
    }
}
