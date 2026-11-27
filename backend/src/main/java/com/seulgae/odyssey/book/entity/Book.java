package com.seulgae.odyssey.book.entity;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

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
 * 문제집 엔티티. GPT가 만든 md 한 권이 한 행이며, 모든 회원이 함께 본다.
 * 챕터·문제는 등록 후 바꾸지 않는다. 제목·설명·태그·숨김만 등록자가 바꿀 수 있다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see "tb_odsy_book"
 */
@Entity
@Table(name = "tb_odsy_book")
public class Book extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "book_id")
    private Long id;

    @Column(name = "owner_member_id")
    private Long ownerMemberId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 20)
    private BookCategory category;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "tags", length = 500)
    private String tags;

    @Column(name = "intro_md")
    private String introMd;

    @Column(name = "chapter_count", nullable = false)
    private int chapterCount;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    @Column(name = "subscriber_count", nullable = false)
    private int subscriberCount;

    @Column(name = "hidden", nullable = false)
    private boolean hidden;

    @Column(name = "source_md", nullable = false, updatable = false)
    private String sourceMd;

    protected Book() {
    }

    public Book(Long ownerMemberId, String title, BookCategory category, String description, List<String> tags,
                String introMd, String sourceMd) {
        this.ownerMemberId = ownerMemberId;
        this.category = category;
        this.introMd = introMd;
        this.sourceMd = sourceMd;
        changeInfo(title, description, tags);
    }

    /**
     * 챕터 수·문제 수를 기록한다. (등록 직후 한 번)
     *
     * @param chapters (int) 챕터 수
     * @param questions (int) 문제 수
     */
    public void replaceCounts(int chapters, int questions) {
        this.chapterCount = chapters;
        this.questionCount = questions;
    }

    /**
     * 제목·설명·태그를 바꾼다.
     *
     * @param title (String) 제목
     * @param description (String) 한 줄 설명 (없으면 null)
     * @param tags (List&lt;String&gt;) 태그 목록 (없으면 null)
     */
    public void changeInfo(String title, String description, List<String> tags) {
        this.title = title;
        this.description = description == null || description.isBlank() ? null : description.strip();
        this.tags = tags == null ? null : joinTags(tags);
    }

    /**
     * 숨김 여부를 바꾼다. 숨긴 책은 새 구독·검색에서 빠진다.
     *
     * @param hidden (boolean) 숨길지 여부
     */
    public void changeHidden(boolean hidden) {
        this.hidden = hidden;
    }

    /**
     * 구독자 수를 1 늘린다.
     */
    public void increaseSubscribers() {
        this.subscriberCount++;
    }

    /**
     * 구독자 수를 1 줄인다. (0 아래로는 내려가지 않는다)
     */
    public void decreaseSubscribers() {
        this.subscriberCount = Math.max(0, subscriberCount - 1);
    }

    /**
     * 등록한 회원인지 확인한다.
     *
     * @param memberId (Long) 확인할 회원 ID
     * @return 등록자면 true
     */
    public boolean isOwnedBy(Long memberId) {
        return ownerMemberId != null && Objects.equals(ownerMemberId, memberId);
    }

    /**
     * 태그를 목록으로 돌려준다.
     *
     * @return 태그 목록 (없으면 빈 목록)
     */
    public List<String> tagList() {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(",")).map(String::strip).filter(t -> !t.isEmpty()).toList();
    }

    // 쉼표는 구분자라 태그 안에서는 공백으로 바꾼다
    private static String joinTags(List<String> tags) {
        String joined = String.join(",", tags.stream()
                .filter(Objects::nonNull).map(t -> t.replace(',', ' ').strip()).filter(t -> !t.isEmpty())
                .distinct().toList());
        return joined.isEmpty() ? null : joined;
    }

    public Long getId() {
        return id;
    }

    public Long getOwnerMemberId() {
        return ownerMemberId;
    }

    public String getTitle() {
        return title;
    }

    public BookCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getIntroMd() {
        return introMd;
    }

    public int getChapterCount() {
        return chapterCount;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public int getSubscriberCount() {
        return subscriberCount;
    }

    public boolean isHidden() {
        return hidden;
    }

    public String getSourceMd() {
        return sourceMd;
    }
}
