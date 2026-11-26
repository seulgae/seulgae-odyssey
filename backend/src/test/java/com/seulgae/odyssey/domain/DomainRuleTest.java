package com.seulgae.odyssey.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import com.seulgae.odyssey.job.entity.JobApplication;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.study.entity.Study;
import com.seulgae.odyssey.study.entity.StudyStatus;
import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.entity.TodoPriority;
import org.junit.jupiter.api.Test;

/**
 * 엔티티에 들어 있는 규칙만 검증하는 순수 단위 테스트 (Spring 없이 실행).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.study.entity.Study
 */
class DomainRuleTest {

    @Test
    void studyProgressAndStatusAreDerivedFromAmounts() {
        Study study = new Study(1L, "토비의 스프링", "책", "챕터", 30, 0, null, null, null);
        assertThat(study.status()).isEqualTo(StudyStatus.NOT_STARTED);
        assertThat(study.progressPercent()).isZero();

        study.changeProgress(10);
        assertThat(study.status()).isEqualTo(StudyStatus.IN_PROGRESS);
        assertThat(study.progressPercent()).isEqualTo(33); // 33.3 → 버림

        study.changeProgress(30);
        assertThat(study.status()).isEqualTo(StudyStatus.COMPLETED);
        assertThat(study.progressPercent()).isEqualTo(100);
    }

    @Test
    void studyProgressCannotExceedTotal() {
        Study study = new Study(1L, "강의", null, null, 10, 0, null, null, null);
        assertThatThrownBy(() -> study.changeProgress(11)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> study.changeProgress(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(study.getUnit()).isEqualTo("강"); // 단위 미입력 시 기본값
    }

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

    @Test
    void jobApplicationFillsAppliedDateWhenLeavingInterested() {
        JobApplication job = new JobApplication(1L, "슬개테크", "백엔드", null, null, null, null, null, null);
        assertThat(job.getStatus()).isEqualTo(JobApplicationStatus.INTERESTED);
        assertThat(job.getAppliedDate()).isNull();

        job.changeStatus(JobApplicationStatus.APPLIED);
        assertThat(job.getAppliedDate()).isNotNull();

        LocalDate given = LocalDate.of(2026, 11, 1);
        JobApplication applied = new JobApplication(1L, "A사", null, JobApplicationStatus.INTERVIEW, null, null,
                given, null, null);
        assertThat(applied.getAppliedDate()).isEqualTo(given); // 입력한 지원일은 유지
    }
}
