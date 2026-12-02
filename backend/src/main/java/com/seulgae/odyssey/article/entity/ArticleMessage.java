package com.seulgae.odyssey.article.entity;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 기사 토론 메시지 한 건. 내 생각(ME) 또는 붙여넣은 AI 답변(AI)이다.
 *
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see "tb_odsy_article_message"
 */
@Entity
@Table(name = "tb_odsy_article_message")
public class ArticleMessage extends BaseTimeEntity {

    /**
     * 메시지를 쓴 쪽.
     */
    public enum Role {
        /** 나 */
        ME,
        /** AI (붙여넣은 답변) */
        AI
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "article_message_id")
    private Long id;

    @Column(name = "article_id", nullable = false, updatable = false)
    private Long articleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 10, updatable = false)
    private Role role;

    @Column(name = "content", nullable = false, updatable = false)
    private String content;

    protected ArticleMessage() {
    }

    public ArticleMessage(Long articleId, Role role, String content) {
        this.articleId = articleId;
        this.role = role;
        this.content = content;
    }

    public Long getId() {
        return id;
    }

    public Long getArticleId() {
        return articleId;
    }

    public Role getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }
}
