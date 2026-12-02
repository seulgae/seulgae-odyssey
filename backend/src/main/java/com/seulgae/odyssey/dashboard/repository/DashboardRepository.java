package com.seulgae.odyssey.dashboard.repository;

import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.dashboard.dto.StatusCountDTO;
import com.seulgae.odyssey.dashboard.dto.StudySummaryDTO;
import com.seulgae.odyssey.dashboard.dto.DevAssignmentSummaryDTO;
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
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.dashboard.service.DashboardService
 */
@Mapper
public interface DashboardRepository {

    /**
     * 일반 할 일 건수를 집계한다. (남은 / 오늘 마감 / 기한 지남 / 보류 / 완료) 개발 과제는 뺀다.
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
               AND NOT development_assignment
            """)
    TodoSummaryDTO summarizeTodos(@Param("memberId") Long memberId, @Param("today") LocalDate today);

    /**
     * 개발 과제 건수를 집계한다. (남은 / 기간 진행 중 / 기한 지남 / 완료)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param today (LocalDate) 한국 시간 기준 오늘
     * @return 개발 과제 집계
     */
    @Select("""
            SELECT count(*) FILTER (WHERE NOT completed) AS open_count,
                   count(*) FILTER (WHERE NOT completed AND coalesce(start_date, due_date) <= #{today}
                                    AND due_date >= #{today})               AS in_progress_count,
                   count(*) FILTER (WHERE NOT completed AND due_date < #{today}) AS overdue_count,
                   count(*) FILTER (WHERE completed)     AS completed_count
              FROM tb_odsy_todo
             WHERE member_id = #{memberId}
               AND development_assignment
            """)
    DevAssignmentSummaryDTO summarizeDevAssignments(@Param("memberId") Long memberId, @Param("today") LocalDate today);

    /**
     * 학습 진도를 집계한다. (전체 / 진행 중 / 완료 / 평균 진행률)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 학습 집계
     */
    @Select("""
            SELECT count(*)                                                                    AS total_count,
                   count(*) FILTER (WHERE current_amount > 0 AND current_amount < total_amount) AS in_progress_count,
                   count(*) FILTER (WHERE current_amount >= total_amount)                      AS completed_count,
                   COALESCE(ROUND(AVG(current_amount * 100.0 / total_amount)), 0)::int         AS average_progress
              FROM tb_odsy_study
             WHERE member_id = #{memberId}
            """)
    StudySummaryDTO summarizeStudies(@Param("memberId") Long memberId);

    /**
     * 지원 현황을 단계별로 센다. 건수가 0 인 단계는 결과에 없다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 단계별 건수 목록
     */
    @Select("""
            SELECT status, count(*) AS count
              FROM tb_odsy_job_application
             WHERE member_id = #{memberId}
             GROUP BY status
            """)
    List<StatusCountDTO> countJobApplicationsByStatus(@Param("memberId") Long memberId);
}
