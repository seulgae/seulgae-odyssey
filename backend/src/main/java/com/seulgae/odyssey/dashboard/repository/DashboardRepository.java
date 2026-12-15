package com.seulgae.odyssey.dashboard.repository;

import java.time.LocalDate;

import com.seulgae.odyssey.dashboard.dto.TodoSummaryDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 대시보드 집계 전용 MyBatis Mapper. (조회만 한다)
 * 집계·조건부 COUNT 처럼 SQL 이 더 읽기 쉬운 쿼리는 JPA 대신 MyBatis 로 작성한다.
 * '오늘'은 DB 서버 시간대가 아니라 애플리케이션(한국 시간) 기준 날짜를 파라미터로 받는다.
 *
 * @author seulgae
 * @version 1.2, 할 일만 남김
 * @see com.seulgae.odyssey.dashboard.service.DashboardService
 */
@Mapper
public interface DashboardRepository {

    /**
     * 할 일 건수를 집계한다. (남은 / 오늘 마감 / 기한 지남 / 보류 / 완료)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param today (LocalDate) 한국 시간 기준 오늘
     * @return 할 일 집계
     */
    @Select("""
            SELECT count(*) FILTER (WHERE NOT completed)                          AS open_count,
                   count(*) FILTER (WHERE NOT completed AND due_date = #{today}) AS due_today_count,
                   count(*) FILTER (WHERE NOT completed AND due_date < #{today}) AS overdue_count,
                   count(*) FILTER (WHERE NOT completed AND held)                 AS held_count,
                   count(*) FILTER (WHERE completed)                              AS completed_count
              FROM tb_odsy_todo
             WHERE member_id = #{memberId}
            """)
    TodoSummaryDTO summarizeTodos(@Param("memberId") Long memberId, @Param("today") LocalDate today);
}
