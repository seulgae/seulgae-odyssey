package com.seulgae.odyssey.article.entity;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 업계 기사 스크랩. AI 가 찾아 준 기사 후보 중 내가 고른 한 건과 그에 대한 내 코멘트다. (회원별, 나만 봄)
 *
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see "tb_odsy_article"
 */
@Entity
@Table(name = "tb_odsy_article")
public class Article extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "article_id")
    private Long id;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "title", nullable = false, length = 300, updatable = false)
    private String title;

    @Column(name = "source", length = 100, updatable = false)
    private String source;

    @Column(name = "url", nullable = false, length = 1000, updatable = false)
    private String url;

    @Column(name = "url_key", nullable = false, length = 1000, updatable = false)
    private String urlKey;

    @Column(name = "published_on", updatable = false)
    private LocalDate publishedOn;

    @Column(name = "summary", updatable = false)
    private String summary;

    @Column(name = "why_it_matters", updatable = false)
    private String whyItMatters;

    // 쉼표로 이은 태그 (없으면 null)
    @Column(name = "tags", length = 500, updatable = false)
    private String tags;

    @Column(name = "my_comment")
    private String myComment;

    protected Article() {
    }

    /**
     * AI 후보에서 고른 기사를 만든다.
     *
     * @param memberId (Long) 회원 ID
     * @param candidate (ArticleDraft) 검사를 마친 기사 후보
     * @param urlKey (String) 중복 판단용 링크 키
     */
    public Article(Long memberId, ArticleDraft candidate, String urlKey) {
        this.memberId = memberId;
        this.title = candidate.title();
        this.source = candidate.source();
        this.url = candidate.url();
        this.urlKey = urlKey;
        this.publishedOn = candidate.publishedOn();
        this.summary = candidate.summary();
        this.whyItMatters = candidate.whyItMatters();
        this.tags = candidate.tags().isEmpty() ? null : String.join(",", candidate.tags());
    }

    /**
     * 내 코멘트를 고쳐 쓴다.
     *
     * @param comment (String) 코멘트 (비어 있으면 지운다)
     */
    public void writeComment(String comment) {
        this.myComment = comment == null || comment.isBlank() ? null : comment.strip();
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getTitle() {
        return title;
    }

    public String getSource() {
        return source;
    }

    public String getUrl() {
        return url;
    }

    public String getUrlKey() {
        return urlKey;
    }

    public LocalDate getPublishedOn() {
        return publishedOn;
    }

    public String getSummary() {
        return summary;
    }

    public String getWhyItMatters() {
        return whyItMatters;
    }

    /**
     * 태그 목록.
     *
     * @return 태그 (없으면 빈 목록)
     */
    public List<String> getTags() {
        return tags == null || tags.isBlank() ? List.of() : Arrays.asList(tags.split(","));
    }

    public String getMyComment() {
        return myComment;
    }
}
