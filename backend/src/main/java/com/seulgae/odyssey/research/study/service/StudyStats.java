package com.seulgae.odyssey.research.study.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 학습실 홈의 기록 숫자(연속 학습일, 정답률, 이번 주 시작일)를 계산한다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see "None"
 */
public final class StudyStats {

    private StudyStats() {
    }

    /**
     * 오늘(오늘 아직 안 풀었으면 어제)부터 거꾸로 하루도 빠짐없이 기록이 있는 날 수를 센다.
     *
     * @param daysWithAttempts 기록이 있는 날짜들(순서 무관)
     * @param today 오늘(한국 날짜)
     * @return 연속 학습일
     */
    public static int streak(List<LocalDate> daysWithAttempts, LocalDate today) {
        Set<LocalDate> days = new HashSet<>(daysWithAttempts);
        LocalDate day = days.contains(today) ? today : today.minusDays(1);
        int count = 0;
        while (days.contains(day)) {
            count++;
            day = day.minusDays(1);
        }
        return count;
    }

    /**
     * 정답률을 계산한다. 일부 맞음은 0.5 로 센다.
     *
     * @param correct 맞음 수
     * @param partial 일부 맞음 수
     * @param total 전체 기록 수
     * @return 0~1 정답률, 기록이 없으면 null
     */
    public static Double accuracy(long correct, long partial, long total) {
        if (total == 0) {
            return null;
        }
        return (correct + 0.5 * partial) / total;
    }

    /**
     * 그 날이 속한 주의 월요일을 구한다.
     *
     * @param today 기준 날짜
     * @return 그 주 월요일
     */
    public static LocalDate weekStart(LocalDate today) {
        return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
