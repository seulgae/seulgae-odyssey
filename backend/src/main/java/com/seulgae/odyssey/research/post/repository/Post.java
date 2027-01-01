package com.seulgae.odyssey.research.post.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * 공부 노트 글 엔티티이며 삭제는 deletedAt 만 채우는 소프트 삭제이다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see PostRepository
 */
@Entity
@Table(name = "tb_lab_post", schema = "tech_lab")
public class Post {

    /** 목록에서 정리 상태를 제한하지 않을 때 사용하는 값이다. */
    public static final String ALL_STATUSES = "all";

    /** 정리 중 상태 값이다. */
    public static final String STATUS_DRAFT = "draft";

    /** 정리됨 상태 값이다. */
    public static final String STATUS_DONE = "done";

    /** 사용 안 함 상태 값이다. */
    public static final String STATUS_UNUSED = "unused";

    public static final String STATUS_PATTERN = STATUS_DRAFT + "|" + STATUS_DONE + "|" + STATUS_UNUSED;
    public static final String STATUS_ERROR = "정리 상태는 draft, done, unused 중 하나여야 합니다.";

    /**
     * 정리 상태 값으로 쓸 수 있는지 확인한다.
     *
     * @param value 확인할 값
     * @return draft 또는 done 이면 true
     */
    public static boolean isStatus(String value) {
        return STATUS_DRAFT.equals(value) || STATUS_DONE.equals(value) || STATUS_UNUSED.equals(value);
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120, updatable = false)
    private String slug;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(name = "body_md", nullable = false, columnDefinition = "text")
    private String bodyMd;

    @Column(name = "category_id", length = 40)
    private String categoryId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private String[] tags;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(nullable = false, length = 10)
    private String status;

    @Column(name = "done_at")
    private OffsetDateTime doneAt;

    @Column(name = "content_changed_at", nullable = false)
    private OffsetDateTime contentChangedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    /** JPA 가 사용하는 기본 생성자이다. */
    protected Post() {
    }

    /**
     * 새 글을 만든다. 수정 시각은 작성 시각과 같게 시작한다.
     *
     * @param slug 글 주소
     * @param title 제목
     * @param summary 요약
     * @param bodyMd 마크다운 본문
     * @param categoryId 카테고리 식별자(없으면 null)
     * @param tags 태그 목록
     * @param createdAt 작성 시각
     */
    public Post(String slug, String title, String summary, String bodyMd, String categoryId,
                String[] tags, OffsetDateTime createdAt) {
        this(slug, title, summary, bodyMd, categoryId, tags, STATUS_DONE, createdAt);
    }

    /**
     * 정리 상태를 정해 새 글을 만든다. 수정·내용 변경 시각은 작성 시각과 같게 시작한다.
     *
     * @param slug 글 주소
     * @param title 제목
     * @param summary 요약
     * @param bodyMd 마크다운 본문
     * @param categoryId 카테고리 식별자(없으면 null)
     * @param tags 태그 목록
     * @param status 정리 상태(draft, done)
     * @param createdAt 작성 시각
     */
    public Post(String slug, String title, String summary, String bodyMd, String categoryId,
                String[] tags, String status, OffsetDateTime createdAt) {
        this.slug = slug;
        this.title = title;
        this.summary = summary;
        this.bodyMd = bodyMd;
        this.categoryId = categoryId;
        this.tags = tags;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
        this.contentChangedAt = createdAt;
        this.status = status;
        this.doneAt = STATUS_DONE.equals(status) ? createdAt : null;
    }

    /**
     * 글 내용을 바꾸고 수정 시각을 갱신한다. 제목·본문이 실제로 달라졌을 때만 내용 변경 시각을 바꾼다.
     *
     * @param title 제목
     * @param summary 요약
     * @param bodyMd 마크다운 본문
     * @param categoryId 카테고리 식별자(없으면 null)
     * @param tags 태그 목록
     * @param status 정리 상태(draft, done)
     * @param now 수정 시각
     */
    public void update(String title, String summary, String bodyMd, String categoryId, String[] tags, String status,
                       OffsetDateTime now) {
        if (!this.title.equals(title) || !this.bodyMd.equals(bodyMd)) {
            this.contentChangedAt = now;
        }
        this.title = title;
        this.summary = summary;
        this.bodyMd = bodyMd;
        this.categoryId = categoryId;
        this.tags = tags;
        changeStatus(status, now);
        this.updatedAt = now;
    }

    /**
     * 정리 상태만 바꾼다. 정리됨이 되면 그 시각을 남기고, 다른 상태로 옮기면 비운다.
     * 수정 시각과 내용 변경 시각은 건드리지 않는다.
     *
     * @param status 정리 상태(draft, done)
     * @param now 바꾼 시각
     */
    public void changeStatus(String status, OffsetDateTime now) {
        if (status.equals(this.status)) {
            return;
        }
        this.doneAt = STATUS_DONE.equals(status) ? now : null;
        this.status = status;
    }

    /**
     * 글을 삭제 처리한다.
     *
     * @param now 삭제 시각
     */
    public void markDeleted(OffsetDateTime now) {
        this.deletedAt = now;
    }

    /** @return 글 식별자 */
    public Long getId() { return id; }

    /** @return 글 주소 */
    public String getSlug() { return slug; }

    /** @return 제목 */
    public String getTitle() { return title; }

    /** @return 요약 */
    public String getSummary() { return summary; }

    /** @return 마크다운 본문 */
    public String getBodyMd() { return bodyMd; }

    /** @return 카테고리 식별자(없으면 null) */
    public String getCategoryId() { return categoryId; }

    /** @return 태그 목록 */
    public String[] getTags() { return tags; }

    /** @return 작성 시각 */
    public OffsetDateTime getCreatedAt() { return createdAt; }

    /** @return 수정 시각 */
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    /** @return 삭제 시각(삭제되지 않았으면 null) */
    public OffsetDateTime getDeletedAt() { return deletedAt; }

    /** @return 정리 상태(draft, done) */
    public String getStatus() { return status; }

    /** @return 정리됨이 된 시각(다른 상태면 null) */
    public OffsetDateTime getDoneAt() { return doneAt; }

    /** @return 제목·본문이 마지막으로 바뀐 시각 */
    public OffsetDateTime getContentChangedAt() { return contentChangedAt; }

    /** @return 삭제된 글이면 true */
    public boolean isDeleted() { return deletedAt != null; }
}
