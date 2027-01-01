package com.seulgae.odyssey.research.category.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * 글 카테고리(평평한 목록) 엔티티이며 글을 저장할 때 새 이름이면 만들어진다.
 *
 * @author seulgae
 * @version 1.1, 시드 그룹 제거와 사용자 생성 카테고리
 * @see CategoryRepository
 */
@Entity
@Table(name = "tb_lab_category", schema = "tech_lab")
public class Category {

    @Id
    private String id;

    @Column(nullable = false, length = 80)
    private String label;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /** JPA 가 사용하는 기본 생성자이다. */
    protected Category() {
    }

    public Category(String id, String label, OffsetDateTime createdAt) {
        this.id = id;
        this.label = label;
        this.createdAt = createdAt;
    }

    /** @return 카테고리 식별자 */
    public String getId() { return id; }

    /** @return 카테고리 표시 이름 */
    public String getLabel() { return label; }

    /** @return 만든 시각 */
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
