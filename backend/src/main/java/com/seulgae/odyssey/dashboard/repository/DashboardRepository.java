package com.seulgae.odyssey.dashboard.repository;

import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.dashboard.dto.JobStatusCountDTO;
import com.seulgae.odyssey.dashboard.dto.RecentJobApplicationDTO;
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
 * @version 1.3, 지원 현황 조회 추가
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

    /**
     * 회원의 지원 내역을 단계별로 집계한다.
     * @param memberId 로그인 회원 ID
     * @return 기록이 있는 단계와 각 건수
     */
    @Select("""
            SELECT status, count(*) AS count
              FROM tb_odsy_job_application
             WHERE member_id = #{memberId}
             GROUP BY status
            """)
    List<JobStatusCountDTO> countJobApplicationsByStatus(@Param("memberId") Long memberId);

    /**
     * 회원의 최근 수정 내역을 조회한다.
     * @param memberId 로그인 회원 ID
     * @param limit 표시할 최대 건수
     * @return 최근 지원 내역 요약
     */
    @Select("""
            SELECT job_application_id AS id, company_name, position_title, status, applied_date
              FROM tb_odsy_job_application
             WHERE member_id = #{memberId}
             ORDER BY updated_at DESC, job_application_id DESC
             LIMIT #{limit}
            """)
    List<RecentJobApplicationDTO> findRecentJobApplications(@Param("memberId") Long memberId, @Param("limit") int limit);
}
