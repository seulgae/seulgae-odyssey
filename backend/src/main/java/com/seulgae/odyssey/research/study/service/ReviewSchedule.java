package com.seulgae.odyssey.research.study.service;

import com.seulgae.odyssey.research.study.repository.AttemptResult;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * 복습 규칙을 계산한다. 맞히면 단계가 올라가 1·3·7·30일 뒤에 다시 나오고, 틀리거나 일부 맞으면
 * 1단계(내일)로 돌아가 오답 노트에 들어간다. 오답 노트는 연속 두 번 맞히면 빠진다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see AttemptResult
 */
public final class ReviewSchedule {

    /** "오늘"을 정하는 시간대(한국). */
    public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    /** 가장 높은 복습 단계이다. */
    public static final int MAX_STAGE = 4;

    /* 단계 번호로 바로 꺼내는 다음 복습까지의 날 수(0단계는 쓰지 않음) */
    private static final int[] INTERVAL_DAYS = {0, 1, 3, 7, 30};

    /* 오답 노트에서 빼는 연속 정답 수 */
    private static final int STREAK_TO_LEAVE_WRONG_NOTE = 2;

    /**
     * 한 문제의 복습 상태이다.
     *
     * @param stage 복습 단계(0 아직 안 풂, 1~4)
     * @param nextReviewOn 다음 복습일(안 풀었으면 null)
     * @param inWrongNote 오답 노트에 있음
     * @param correctStreak 연속 정답 수
     */
    public record State(int stage, LocalDate nextReviewOn, boolean inWrongNote, int correctStreak) {
    }

    private ReviewSchedule() {
    }

    /**
     * 풀이 결과 하나를 반영한 새 복습 상태를 계산한다.
     *
     * @param current 지금 복습 상태
     * @param result 풀이 결과
     * @param today 오늘(한국 날짜)
     * @return 새 복습 상태
     */
    public static State apply(State current, AttemptResult result, LocalDate today) {
        if (result != AttemptResult.CORRECT) {
            return new State(1, today.plusDays(INTERVAL_DAYS[1]), true, 0);
        }
        int stage = Math.min(current.stage() + 1, MAX_STAGE);
        int streak = current.correctStreak() + 1;
        boolean inWrongNote = current.inWrongNote() && streak < STREAK_TO_LEAVE_WRONG_NOTE;
        return new State(stage, today.plusDays(INTERVAL_DAYS[stage]), inWrongNote, streak);
    }

    /**
     * 시계 기준 한국 날짜로 오늘을 구한다.
     *
     * @param clock 시계
     * @return 오늘(한국 날짜)
     */
    public static LocalDate today(Clock clock) {
        return LocalDate.now(clock.withZone(ZONE));
    }
}
