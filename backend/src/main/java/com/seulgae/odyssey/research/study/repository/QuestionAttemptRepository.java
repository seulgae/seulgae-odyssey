package com.seulgae.odyssey.research.study.repository;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 풀이 기록 저장소이다. 정답률·연속 학습일·오답 횟수를 센다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionAttempt
 */
public interface QuestionAttemptRepository extends JpaRepository<QuestionAttempt, Long> {

    /**
     * 기간 안의 기록 수를 센다. 삭제된 글·숨긴 문제의 기록은 빼고, 카테고리가 있으면 그 카테고리만 센다.
     *
     * @param category 카테고리 식별자(null 이면 전체)
     * @param since 이 시각 이후
     * @return 기록 수
     */
    @Query(value = """
            SELECT count(*) AS "total",
                   count(*) FILTER (WHERE a.result = 'correct') AS "correct",
                   count(*) FILTER (WHERE a.result = 'partial') AS "partial"
            FROM tech_lab.tb_lab_question_attempt a
            JOIN tech_lab.tb_lab_question q ON q.id = a.question_id
            JOIN tech_lab.tb_lab_post p ON p.id = q.post_id
            WHERE a.attempted_at >= :since
              AND p.deleted_at IS NULL AND q.hidden = FALSE
              AND (CAST(:category AS text) IS NULL OR p.category_id = :category)
            """, nativeQuery = true)
    StudyRows.Tally tallySince(@Param("category") String category, @Param("since") OffsetDateTime since);

    /**
     * 기록이 있는 한국 날짜를 최근 것부터 400일까지 가져온다(연속 학습일 계산용, 카테고리 무관).
     *
     * @return yyyy-MM-dd 날짜 문자열
     */
    @Query(value = """
            SELECT to_char(d, 'YYYY-MM-DD') FROM (
              SELECT DISTINCT CAST(a.attempted_at AT TIME ZONE 'Asia/Seoul' AS date) AS d
              FROM tech_lab.tb_lab_question_attempt a
            ) days
            ORDER BY d DESC LIMIT 400
            """, nativeQuery = true)
    List<String> recentDays();

    /**
     * 문제별 틀림 횟수와 마지막 답을 가져온다.
     *
     * @param questionIds 문제 식별자들
     * @return 문제별 기록 요약
     */
    @Query(value = """
            SELECT a.question_id AS "questionId",
                   count(*) FILTER (WHERE a.result IN ('wrong', 'partial')) AS "wrongCount",
                   (array_agg(a.answer ORDER BY a.attempted_at DESC, a.id DESC))[1] AS "lastAnswer"
            FROM tech_lab.tb_lab_question_attempt a
            WHERE a.question_id IN (:ids)
            GROUP BY a.question_id
            """, nativeQuery = true)
    List<StudyRows.WrongStats> wrongStats(@Param("ids") Collection<Long> questionIds);
}
