package com.seulgae.odyssey.notification.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 아침 요약에 들어갈 숫자. 0인 항목은 문장에서 뺀다.
 *
 * @param todayTodos (long) 오늘 마감인 미완료 할 일
 * @param overdueTodos (long) 마감일이 지난 미완료 할 일
 * @param upcomingAssignments (long) 내일부터 3일 안에 마감하는 미완료 개발 과제
 * @param upcomingJobs (long) 오늘부터 3일 안에 마감하는 지원 현황 (관심·지원 완료)
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.DailySummaryService
 */
public record DailySummaryCountsDTO(long todayTodos, long overdueTodos, long upcomingAssignments,
                                    long upcomingJobs) {

    /** 아침 요약 제목 */
    public static final String TITLE = "오늘의 오디세이";

    /**
     * 알림 문장을 만든다.
     *
     * @return 제목·내용·이동 경로 (알릴 것이 없으면 empty)
     */
    public Optional<NotificationTextDTO> toText() {
        List<String> parts = new ArrayList<>();
        if (todayTodos > 0) {
            parts.add("오늘 마감 할 일 " + todayTodos + "개");
        }
        if (overdueTodos > 0) {
            parts.add("기한 지난 할 일 " + overdueTodos + "개");
        }
        if (upcomingAssignments > 0) {
            parts.add("3일 안에 마감하는 개발 과제 " + upcomingAssignments + "개");
        }
        if (upcomingJobs > 0) {
            parts.add("지원 마감 임박 " + upcomingJobs + "건");
        }
        if (parts.isEmpty()) {
            return Optional.empty();
        }
        String link = todayTodos + overdueTodos > 0 ? "/todos" : upcomingAssignments > 0 ? "/dev-assignments" : "/jobs";
        return Optional.of(new NotificationTextDTO(TITLE, String.join(" · ", parts), link));
    }
}
