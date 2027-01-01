package com.seulgae.odyssey.research.study.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 학습실 문제 저장소이다. 풀 문제 고르기와 홈 숫자 쿼리는 삭제된 글·숨긴 문제를 늘 뺀다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see Question
 */
public interface QuestionRepository extends JpaRepository<Question, Long> {

    /** 한 문제에 대한 점수와 복습 일정 갱신을 순서대로 처리한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM Question q WHERE q.id = :id")
    Optional<Question> findForAttempt(@Param("id") Long id);

    /** 풀이 대상 공통 조건: 살아 있는 글, 숨기지 않은 문제, 카테고리(있으면). */
    String LIVE = """
            FROM tech_lab.tb_lab_question q
            JOIN tech_lab.tb_lab_post p ON p.id = q.post_id
            WHERE p.deleted_at IS NULL
              AND q.hidden = FALSE
              AND (CAST(:category AS text) IS NULL OR p.category_id = :category)
            """;

    /**
     * 한 글의 문제를 만든 순서로 가져온다(숨긴 문제 포함).
     *
     * @param postId 글 식별자
     * @return 문제 목록
     */
    List<Question> findByPostIdOrderByIdAsc(Long postId);

    /**
     * 한 글의 숨기지 않은 문제를 만든 순서로 가져온다(글 하나 풀기).
     *
     * @param postId 글 식별자
     * @return 문제 목록
     */
    List<Question> findByPostIdAndHiddenFalseOrderByIdAsc(Long postId);

    /**
     * 오늘까지 복습할 문제를 오래 밀린 것, 낮은 단계 순으로 고른다(같으면 무작위).
     *
     * @param category 카테고리 식별자(null 이면 전체)
     * @param today 오늘(한국 날짜)
     * @param limit 최대 개수
     * @return 문제 목록
     */
    @Query(value = "SELECT q.* " + LIVE + " AND q.next_review_on <= :today "
            + "ORDER BY q.next_review_on, q.review_stage, random() LIMIT :limit", nativeQuery = true)
    List<Question> findDue(@Param("category") String category, @Param("today") LocalDate today, @Param("limit") int limit);

    /**
     * 오답 노트 문제를 오래 안 푼 것부터 고른다.
     *
     * @param category 카테고리 식별자(null 이면 전체)
     * @param limit 최대 개수
     * @return 문제 목록
     */
    @Query(value = "SELECT q.* " + LIVE + " AND q.in_wrong_note "
            + "ORDER BY q.last_attempted_at NULLS FIRST, q.id LIMIT :limit", nativeQuery = true)
    List<Question> findWrong(@Param("category") String category, @Param("limit") int limit);

    /**
     * 아직 안 푼 문제를 만든 순서로 고른다.
     *
     * @param category 카테고리 식별자(null 이면 전체)
     * @param limit 최대 개수
     * @return 문제 목록
     */
    @Query(value = "SELECT q.* " + LIVE + " AND q.review_stage = 0 "
            + "ORDER BY q.created_at, q.id LIMIT :limit", nativeQuery = true)
    List<Question> findNew(@Param("category") String category, @Param("limit") int limit);

    /**
     * 전체에서 무작위로 고른다.
     *
     * @param category 카테고리 식별자(null 이면 전체)
     * @param limit 최대 개수
     * @return 문제 목록
     */
    @Query(value = "SELECT q.* " + LIVE + " ORDER BY random() LIMIT :limit", nativeQuery = true)
    List<Question> findMix(@Param("category") String category, @Param("limit") int limit);

    /**
     * 오답 노트 전체를 최근에 푼 것부터 가져온다(카테고리 무관).
     *
     * @return 문제 목록
     */
    @Query(value = "SELECT q.* " + LIVE + " AND q.in_wrong_note "
            + "ORDER BY q.last_attempted_at DESC NULLS LAST, q.id DESC", nativeQuery = true)
    List<Question> findWrongNote(@Param("category") String category);

    /**
     * 홈 네 숫자를 한 번에 센다.
     *
     * @param category 카테고리 식별자(null 이면 전체)
     * @param today 오늘(한국 날짜)
     * @return 숫자
     */
    @Query(value = """
            SELECT count(*) FILTER (WHERE q.next_review_on <= :today) AS "due",
                   count(*) FILTER (WHERE q.in_wrong_note) AS "wrong",
                   count(*) FILTER (WHERE q.review_stage = 0) AS "fresh",
                   count(*) FILTER (WHERE p.content_changed_at > q.post_checked_at) AS "stale"
            """ + LIVE, nativeQuery = true)
    StudyRows.Counts counts(@Param("category") String category, @Param("today") LocalDate today);

    /**
     * 글별 문제 묶음을 최근에 문제를 만든 글부터 가져온다.
     *
     * @param category 카테고리 식별자(null 이면 전체)
     * @param today 오늘(한국 날짜)
     * @return 글별 묶음
     */
    @Query(value = """
            SELECT p.slug AS "slug", p.title AS "title", p.status AS "status", p.category_id AS "categoryId",
                   count(*) AS "count",
                   count(*) FILTER (WHERE q.next_review_on <= :today) AS "due",
                   COALESCE(sum(a.correct), 0) AS "correct",
                   COALESCE(sum(a.partial), 0) AS "partial",
                   COALESCE(sum(a.total), 0) AS "attempts"
            FROM tech_lab.tb_lab_question q
            JOIN tech_lab.tb_lab_post p ON p.id = q.post_id
            LEFT JOIN (
              SELECT question_id,
                     count(*) FILTER (WHERE result = 'correct') AS correct,
                     count(*) FILTER (WHERE result = 'partial') AS partial,
                     count(*) AS total
              FROM tech_lab.tb_lab_question_attempt GROUP BY question_id
            ) a ON a.question_id = q.id
            WHERE p.deleted_at IS NULL
              AND q.hidden = FALSE
              AND (CAST(:category AS text) IS NULL OR p.category_id = :category)
            GROUP BY p.id, p.slug, p.title, p.status, p.category_id
            ORDER BY max(q.created_at) DESC, p.id DESC
            """, nativeQuery = true)
    List<StudyRows.Set> sets(@Param("category") String category, @Param("today") LocalDate today);
}
