package com.seulgae.odyssey.dashboard.repository;

import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.dashboard.dto.StatusCountDTO;
import com.seulgae.odyssey.dashboard.dto.StudySummaryDTO;
import com.seulgae.odyssey.dashboard.dto.TodoSummaryDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 대시보드 집계 전용 MyBatis Mapper. (조회만 한다)
 * 집계·조건부 COUNT 처럼 SQL 이 더 읽기 쉬운 쿼리는 JPA 대신 MyBatis 로 작성한다.
 * '오늘'은 DB 서버 시간대가 아니라 애플리케이션(한국 시간) 기준 날짜를 파라미터로 받는다.
 */
@Mapper
public interface DashboardRepository {

    @Select("""
            SELECT count(*) FILTER (WHERE NOT completed)                          AS open_count,
                   count(*) FILTER (WHERE NOT completed AND due_date = #{today}) AS due_today_count,
                   count(*) FILTER (WHERE NOT completed AND due_date < #{today}) AS overdue_count,
                   count(*) FILTER (WHERE completed)                              AS completed_count
              FROM tb_odsy_todo
             WHERE member_id = #{memberId}
            """)
    TodoSummaryDTO summarizeTodos(@Param("memberId") Long memberId, @Param("today") LocalDate today);

    @Select("""
            SELECT count(*)                                                                    AS total_count,
                   count(*) FILTER (WHERE current_amount > 0 AND current_amount < total_amount) AS in_progress_count,
                   count(*) FILTER (WHERE current_amount >= total_amount)                      AS completed_count,
                   COALESCE(ROUND(AVG(current_amount * 100.0 / total_amount)), 0)::int         AS average_progress
              FROM tb_odsy_study
             WHERE member_id = #{memberId}
            """)
    StudySummaryDTO summarizeStudies(@Param("memberId") Long memberId);

    @Select("""
            SELECT status, count(*) AS count
              FROM tb_odsy_job_application
             WHERE member_id = #{memberId}
             GROUP BY status
            """)
    List<StatusCountDTO> countJobApplicationsByStatus(@Param("memberId") Long memberId);
}
