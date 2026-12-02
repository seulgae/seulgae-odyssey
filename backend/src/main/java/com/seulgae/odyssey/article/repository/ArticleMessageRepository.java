package com.seulgae.odyssey.article.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.article.entity.ArticleMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * 기사 토론 메시지 저장소. 기사 소유 확인은 서비스에서 먼저 한다.
 *
 * @author seulgae
 * @version 1.1, 토론 메시지 삭제
 * @see ArticleMessage
 */
public interface ArticleMessageRepository extends JpaRepository<ArticleMessage, Long> {

    /**
     * 기사의 토론 메시지 (쓴 순서대로).
     *
     * @param articleId (Long) 기사 ID
     * @return 메시지 목록
     */
    List<ArticleMessage> findByArticleIdOrderById(Long articleId);

    /**
     * 기사의 메시지 한 건.
     *
     * @param id (Long) 메시지 ID
     * @param articleId (Long) 기사 ID
     * @return 메시지 (다른 기사의 것이면 empty)
     */
    Optional<ArticleMessage> findByIdAndArticleId(Long id, Long articleId);

    /**
     * 기사별 메시지 수. 결과 한 줄은 [기사 ID, 수] 이다.
     *
     * @param articleIds (Collection&lt;Long&gt;) 기사 ID 목록
     * @return 기사별 메시지 수 (메시지가 없는 기사는 빠진다)
     */
    @Query("select m.articleId, count(m) from ArticleMessage m where m.articleId in :articleIds group by m.articleId")
    List<Object[]> countByArticleIds(Collection<Long> articleIds);
}
