package com.seulgae.odyssey.research.note.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * 글 위 손글씨 필기(획 묶음 하나) 엔티티이다. 본문 블록 순번·해시와 블록 안 상대 위치로 자리를 잡는다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see NoteRepository
 */
@Entity
@Table(name = "tb_lab_note", schema = "tech_lab")
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "post_id", nullable = false, updatable = false)
    private Long postId;

    @Column(name = "block_index", nullable = false)
    private int blockIndex;

    @Column(name = "block_hash", nullable = false, length = 16)
    private String blockHash;

    @Column(name = "anchor_x", nullable = false)
    private double anchorX;

    @Column(name = "anchor_y", nullable = false)
    private double anchorY;

    @Column(name = "ref_width", nullable = false)
    private double refWidth;

    @Column(nullable = false, length = 20, updatable = false)
    private String tool;

    @Column(nullable = false, length = 7, updatable = false)
    private String color;

    @Column(nullable = false, updatable = false)
    private double width;

    @Column(nullable = false, columnDefinition = "text")
    private String strokes;

    @Column(nullable = false)
    private boolean resolved;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /** JPA 가 사용하는 기본 생성자이다. */
    protected Note() {
    }

    /**
     * 새 필기를 만든다. 수정 시각은 작성 시각과 같게 시작한다.
     *
     * @param postId 글 식별자
     * @param anchor 블록 위치
     * @param tool 도구(pen, highlighter)
     * @param color 색(#rrggbb)
     * @param width 기본 굵기(px)
     * @param strokes 획 목록 JSON
     * @param now 작성 시각
     */
    public Note(Long postId, Anchor anchor, String tool, String color, double width, String strokes, OffsetDateTime now) {
        this.postId = postId;
        this.tool = tool;
        this.color = color;
        this.width = width;
        this.strokes = strokes;
        this.createdAt = now;
        moveTo(anchor, now);
    }

    /**
     * 필기를 붙일 블록 위치이다.
     *
     * @param blockIndex 블록 순번
     * @param blockHash 블록 글자 해시
     * @param anchorX 블록 폭 대비 가로 위치
     * @param anchorY 블록 높이 대비 세로 위치
     * @param refWidth 쓸 때의 블록 폭(px)
     * @author 길태형
     * @version 1.0, 손글씨 필기 추가
     * @see Note
     */
    public record Anchor(int blockIndex, String blockHash, double anchorX, double anchorY, double refWidth) {
    }

    /**
     * 필기를 다른 블록 위치에 다시 고정한다.
     *
     * @param anchor 새 블록 위치
     * @param now 수정 시각
     */
    public void moveTo(Anchor anchor, OffsetDateTime now) {
        this.blockIndex = anchor.blockIndex();
        this.blockHash = anchor.blockHash();
        this.anchorX = anchor.anchorX();
        this.anchorY = anchor.anchorY();
        this.refWidth = anchor.refWidth();
        this.updatedAt = now;
    }

    /**
     * 획 목록을 바꾼다(지우개·되돌리기).
     *
     * @param strokes 획 목록 JSON
     * @param now 수정 시각
     */
    public void changeStrokes(String strokes, OffsetDateTime now) {
        this.strokes = strokes;
        this.updatedAt = now;
    }

    /**
     * 반영함 표시를 바꾼다.
     *
     * @param resolved 글에 반영했으면 true
     * @param now 수정 시각
     */
    public void markResolved(boolean resolved, OffsetDateTime now) {
        this.resolved = resolved;
        this.updatedAt = now;
    }

    /** @return 필기 식별자 */
    public Long getId() { return id; }

    /** @return 글 식별자 */
    public Long getPostId() { return postId; }

    /** @return 블록 순번 */
    public int getBlockIndex() { return blockIndex; }

    /** @return 블록 글자 해시 */
    public String getBlockHash() { return blockHash; }

    /** @return 블록 폭 대비 가로 위치 */
    public double getAnchorX() { return anchorX; }

    /** @return 블록 높이 대비 세로 위치 */
    public double getAnchorY() { return anchorY; }

    /** @return 쓸 때의 블록 폭(px) */
    public double getRefWidth() { return refWidth; }

    /** @return 도구 */
    public String getTool() { return tool; }

    /** @return 색 */
    public String getColor() { return color; }

    /** @return 기본 굵기(px) */
    public double getWidth() { return width; }

    /** @return 획 목록 JSON */
    public String getStrokes() { return strokes; }

    /** @return 반영함 표시 */
    public boolean isResolved() { return resolved; }

    /** @return 작성 시각 */
    public OffsetDateTime getCreatedAt() { return createdAt; }

    /** @return 수정 시각 */
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
