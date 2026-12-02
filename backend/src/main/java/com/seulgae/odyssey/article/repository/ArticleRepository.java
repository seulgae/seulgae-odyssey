package com.seulgae.odyssey.article.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.article.entity.Article;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * 업계 기사 스크랩 저장소. 모든 조회는 회원 ID 로 범위를 좁힌다.
 *
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see Article
 */
public interface ArticleRepository extends JpaRepository<Article, Long> {

    /**
     * 내 스크랩 목록 (최근에 담은 순).
     *
     * @param memberId (Long) 회원 ID
     * @return 스크랩 목록
     */
    List<Article> findByMemberIdOrderByIdDesc(Long memberId);

    /**
     * 내 스크랩 한 건.
     *
     * @param id (Long) 기사 ID
     * @param memberId (Long) 회원 ID
     * @return 기사 (남의 것이면 empty)
     */
    Optional<Article> findByIdAndMemberId(Long id, Long memberId);

    /**
     * 이미 스크랩한 링크인지.
     *
     * @param memberId (Long) 회원 ID
     * @param urlKey (String) 정규화한 링크
     * @return 있으면 true
     */
    boolean existsByMemberIdAndUrlKey(Long memberId, String urlKey);

    /**
     * 내가 스크랩한 기사의 원래 링크 (최근 순). AI 에게 다시 가져오지 말라고 알려 줄 때 쓴다.
     *
     * @param memberId (Long) 회원 ID
     * @return 링크 목록
     */
    @Query("select a.url from Article a where a.memberId = :memberId order by a.id desc")
    List<String> findUrlsByMemberId(Long memberId);

    /**
     * 내가 스크랩한 기사의 정규화 링크 (후보 중복 표시용).
     *
     * @param memberId (Long) 회원 ID
     * @return 정규화 링크 목록
     */
    @Query("select a.urlKey from Article a where a.memberId = :memberId")
    List<String> findUrlKeysByMemberId(Long memberId);
}
