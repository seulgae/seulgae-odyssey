package com.seulgae.odyssey.book.entity;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 문제집 챕터. md의 {@code ## } 하나가 한 행이며, 본문에는 문제 블록을 뺀 md가 들어간다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see "tb_odsy_book_chapter"
 */
@Entity
@Table(name = "tb_odsy_book_chapter")
public class BookChapter extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "chapter_id")
    private Long id;

    @Column(name = "book_id", nullable = false, updatable = false)
    private Long bookId;

    @Column(name = "seq", nullable = false, updatable = false)
    private int seq;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "body_md", nullable = false)
    private String bodyMd;

    protected BookChapter() {
    }

    public BookChapter(Long bookId, int seq, String title, String bodyMd) {
        this.bookId = bookId;
        this.seq = seq;
        this.title = title;
        this.bodyMd = bodyMd == null ? "" : bodyMd;
    }

    public Long getId() {
        return id;
    }

    public Long getBookId() {
        return bookId;
    }

    public int getSeq() {
        return seq;
    }

    public String getTitle() {
        return title;
    }

    public String getBodyMd() {
        return bodyMd;
    }
}
