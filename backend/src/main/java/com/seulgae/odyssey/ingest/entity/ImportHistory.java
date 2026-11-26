package com.seulgae.odyssey.ingest.entity;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import com.seulgae.odyssey.ingest.dto.ImportTarget;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * ChatGPT 결과 붙여넣기 이력 엔티티 (원문 + 반영 건수 + 화면).
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see "tb_odsy_import_history"
 */
@Entity
@Table(name = "tb_odsy_import_history")
public class ImportHistory extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "import_history_id")
    private Long id;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    /** 붙여넣은 화면 (V2 시절 행은 null) */
    @Enumerated(EnumType.STRING)
    @Column(name = "target", length = 20)
    private ImportTarget target;

    @Column(name = "raw_text", nullable = false, columnDefinition = "text")
    private String rawText;

    @Column(name = "created_count", nullable = false)
    private int createdCount;

    @Column(name = "updated_count", nullable = false)
    private int updatedCount;

    protected ImportHistory() {
    }

    public ImportHistory(Long memberId, ImportTarget target, String rawText, int createdCount, int updatedCount) {
        this.memberId = memberId;
        this.target = target;
        this.rawText = rawText;
        this.createdCount = createdCount;
        this.updatedCount = updatedCount;
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public ImportTarget getTarget() {
        return target;
    }

    public String getRawText() {
        return rawText;
    }

    public int getCreatedCount() {
        return createdCount;
    }

    public int getUpdatedCount() {
        return updatedCount;
    }
}
