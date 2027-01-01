package com.seulgae.odyssey.research.category.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 카테고리와 카테고리별 글 수를 조회한다.
 *
 * @author seulgae
 * @version 1.1, 이름으로 찾기와 전체 글 수 추가
 * @see Category
 */
public interface CategoryRepository extends JpaRepository<Category, String> {

    List<Category> findAllByOrderByLabelAsc();

    Optional<Category> findByLabelIgnoreCase(String label);

    /**
     * 정리 상태가 같은 삭제되지 않은 글 수를 카테고리별로 센다.
     *
     * @param status 정리 상태(draft, done)
     * @return {카테고리 식별자, 글 수} 행 목록
     */
    @Query(value = "SELECT category_id, count(*) FROM tech_lab.tb_lab_post WHERE deleted_at IS NULL AND (:status = 'all' OR status = :status) "
            + "AND category_id IS NOT NULL GROUP BY category_id",
            nativeQuery = true)
    List<Object[]> countLivePostsByCategory(@Param("status") String status);

    /**
     * 카테고리 없는 글까지 포함해 정리 상태가 같은 삭제되지 않은 글 수를 센다.
     *
     * @param status 정리 상태(draft, done)
     * @return 글 수
     */
    @Query(value = "SELECT count(*) FROM tech_lab.tb_lab_post WHERE deleted_at IS NULL AND (:status = 'all' OR status = :status)", nativeQuery = true)
    long countLivePosts(@Param("status") String status);
}
