package com.seulgae.odyssey.research;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.research.note.dto.request.NoteCreateRequestDTO;
import com.seulgae.odyssey.research.note.dto.request.NoteUpdateRequestDTO;
import com.seulgae.odyssey.research.note.dto.response.NoteResponseDTO;
import com.seulgae.odyssey.research.note.service.NoteService;
import com.seulgae.odyssey.research.post.dto.request.PostRequestDTO;
import com.seulgae.odyssey.research.post.repository.PostRepository;
import com.seulgae.odyssey.research.post.service.PostService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class OfflineResearchController {
    private final PostRepository posts;
    private final PostService postService;
    private final NoteService noteService;

    public OfflineResearchController(PostRepository posts, PostService postService, NoteService noteService) {
        this.posts = posts;
        this.postService = postService;
        this.noteService = noteService;
    }

    // The post lock is shared by ordinary post and note writes so the check and update are atomic.
    @Transactional
    @PostMapping("/api/v1/research/lab/posts/{slug}/offline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void upload(@AuthenticationPrincipal LoginMember member, @PathVariable String slug,
                       @Valid @RequestBody Changes changes) {
        if (member.memberId() != changes.memberId()) {
            throw ResearchApiException.forbidden("글을 저장한 계정으로 다시 로그인해 주세요.");
        }
        var post = posts.findLockedBySlug(slug).filter(item -> !item.isDeleted())
                .orElseThrow(() -> ResearchApiException.notFound("글을 찾을 수 없습니다: " + slug));
        if (!post.getUpdatedAt().isEqual(changes.postVersion())) {
            throw ResearchApiException.conflict("웹에서 글이 변경되어 기기의 수정 내용을 보관했습니다.");
        }
        if (changes.notes() != null) {
            applyNotes(slug, changes.notes());
        }
        if (changes.post() != null) {
            postService.update(slug, changes.post());
        }
    }

    private void applyNotes(String slug, NoteChanges changes) {
        List<NoteResponseDTO> current = noteService.list(slug);
        if (current.size() != changes.versions().size() || current.stream().anyMatch(note -> {
            var version = changes.versions().get(note.id());
            return version == null || !version.isEqual(note.updatedAt());
        })) {
            throw ResearchApiException.conflict("웹에서 필기가 변경되어 기기의 필기를 보관했습니다.");
        }
        changes.deletes().forEach(id -> noteService.delete(slug, id));
        changes.updates().forEach((id, request) -> noteService.update(slug, id, request));
        for (var item : changes.creates()) {
            var note = noteService.create(slug, item.note());
            if (item.resolved()) {
                noteService.update(slug, note.id(), new NoteUpdateRequestDTO(true, null, null));
            }
        }
    }

    public record Changes(@Positive long memberId, @NotNull OffsetDateTime postVersion,
                          @Valid PostRequestDTO post, @Valid NoteChanges notes) {}

    public record NoteChanges(
            @NotNull Map<@Positive Long, @NotNull OffsetDateTime> versions,
            @NotNull List<@Positive Long> deletes,
            @NotNull Map<@Positive Long, @NotNull @Valid NoteUpdateRequestDTO> updates,
            @NotNull List<@NotNull @Valid NewNote> creates) {}

    public record NewNote(@NotNull @Valid NoteCreateRequestDTO note, boolean resolved) {}
}
