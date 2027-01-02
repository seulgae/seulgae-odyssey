package com.seulgae.odyssey.research.post.repository;

import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 글을 조회한다. 목록·이전/다음 글은 삭제된 글을 뺀다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see Post
 */
public interface PostRepository extends JpaRepository<Post, Long> {

    /**
     * 주소로 글을 찾는다. 삭제된 글도 포함한다.
     *
     * @param slug 글 주소
     * @return 찾은 글
     */
    Optional<Post> findBySlug(String slug);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select post from Post post where post.slug = :slug")
    Optional<Post> findLockedBySlug(@Param("slug") String slug);

    /**
     * 삭제된 글을 포함해 같은 주소의 글이 있는지 확인한다.
     *
     * @param slug 글 주소
     * @return 있으면 true
     */
    boolean existsBySlug(String slug);

    /** 목록 검색의 공통 FROM·WHERE 절이다. */
    String FILTER = """
            FROM tech_lab.tb_lab_post p
            WHERE p.deleted_at IS NULL
              AND (:status = 'all' OR p.status = :status)
              AND (CAST(:category AS text) IS NULL OR p.category_id = :category)
              AND (CAST(:tag AS text) IS NULL OR :tag = ANY(p.tags))
              AND (CAST(:q AS text) IS NULL
                   OR strpos(lower(concat_ws(' ', p.title, p.summary, p.body_md)), lower(:q)) > 0)
            """;

    /**
     * 정리 상태·카테고리·태그·검색어로 삭제되지 않은 글을 최신순으로 조회한다.
     *
     * @param status 정리 상태(draft, done)
     * @param category 카테고리 식별자(없으면 null)
     * @param tag 태그(없으면 null)
     * @param q 제목·요약·본문 검색어(없으면 null)
     * @param pageable 페이지 정보
     * @return 글 페이지
     */
    @Query(value = "SELECT p.* " + FILTER + " ORDER BY p.created_at DESC, p.id DESC",
            countQuery = "SELECT count(*) " + FILTER,
            nativeQuery = true)
    Page<Post> search(@Param("status") String status, @Param("category") String category, @Param("tag") String tag,
                      @Param("q") String q, Pageable pageable);

    /**
     * 같은 정리 상태 안에서 바로 이전(더 오래된) 글을 찾는다.
     *
     * @param status 정리 상태
     * @param createdAt 기준 글의 작성 시각
     * @param id 기준 글의 식별자
     * @return 이전 글
     */
    @Query(value = """
            SELECT * FROM tech_lab.tb_lab_post WHERE deleted_at IS NULL AND status = :status
              AND (created_at, id) < (:createdAt, :id)
            ORDER BY created_at DESC, id DESC LIMIT 1
            """, nativeQuery = true)
    Optional<Post> findOlder(@Param("status") String status, @Param("createdAt") OffsetDateTime createdAt, @Param("id") Long id);

    /**
     * 같은 정리 상태 안에서 바로 다음(더 최신) 글을 찾는다.
     *
     * @param status 정리 상태
     * @param createdAt 기준 글의 작성 시각
     * @param id 기준 글의 식별자
     * @return 다음 글
     */
    @Query(value = """
            SELECT * FROM tech_lab.tb_lab_post WHERE deleted_at IS NULL AND status = :status
              AND (created_at, id) > (:createdAt, :id)
            ORDER BY created_at ASC, id ASC LIMIT 1
            """, nativeQuery = true)
    Optional<Post> findNewer(@Param("status") String status, @Param("createdAt") OffsetDateTime createdAt, @Param("id") Long id);
}
