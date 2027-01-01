package com.seulgae.odyssey.research;

import java.time.OffsetDateTime;
import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 해당 회원에게 연결된 기술 연구소 글을 조회한다. */
@RestController
@RequestMapping("/api/v1/research/posts")
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class ResearchPostController {
    private static final String POST_FIELDS = """
            SELECT p.slug, p.title, p.summary, p.status, p.updated_at, p.category
            """;
    private static final String MEMBER_POSTS = """
            FROM odyssey.v_odsy_research_post p
            WHERE p.member_id = :memberId AND p.deleted_at IS NULL
            """;

    private final JdbcClient jdbc;

    public ResearchPostController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 삭제하지 않은 글의 제목과 상태를 최근 수정순으로 반환한다. */
    @GetMapping
    public List<PostSummary> list(@AuthenticationPrincipal LoginMember member) {
        return jdbc.sql(POST_FIELDS + MEMBER_POSTS + "ORDER BY p.updated_at DESC, p.id DESC")
                .param("memberId", member.memberId())
                .query(PostSummary.class)
                .list();
    }

    /** 같은 회원의 미삭제 글에서 지정한 주소의 본문을 조회한다. */
    @GetMapping("/{slug}")
    public PostDetail detail(@AuthenticationPrincipal LoginMember member, @PathVariable String slug) {
        return jdbc.sql(POST_FIELDS.stripTrailing() + ", p.body_md\n" + MEMBER_POSTS + "AND p.slug = :slug")
                .param("memberId", member.memberId())
                .param("slug", slug)
                .query(PostDetail.class)
                .optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "글을 찾을 수 없어요."));
    }

    public record PostSummary(String slug, String title, String summary, String status,
                              OffsetDateTime updatedAt, String category) {}

    public record PostDetail(String slug, String title, String summary, String status,
                             OffsetDateTime updatedAt, String category, String bodyMd) {}
}
