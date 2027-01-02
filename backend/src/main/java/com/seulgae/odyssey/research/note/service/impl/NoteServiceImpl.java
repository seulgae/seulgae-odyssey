package com.seulgae.odyssey.research.note.service.impl;

import com.seulgae.odyssey.research.ResearchApiException;
import com.seulgae.odyssey.research.note.dto.request.NoteCreateRequestDTO;
import com.seulgae.odyssey.research.note.dto.request.NoteCreateRequestDTO.NoteAnchorRequestDTO;
import com.seulgae.odyssey.research.note.dto.request.NoteUpdateRequestDTO;
import com.seulgae.odyssey.research.note.dto.response.NoteResponseDTO;
import com.seulgae.odyssey.research.note.repository.Note;
import com.seulgae.odyssey.research.note.repository.NoteRepository;
import com.seulgae.odyssey.research.note.service.NoteResponseAssembler;
import com.seulgae.odyssey.research.note.service.NoteService;
import com.seulgae.odyssey.research.note.service.NoteStrokeCodec;
import com.seulgae.odyssey.research.post.repository.Post;
import com.seulgae.odyssey.research.post.repository.PostRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 손글씨 필기 업무 규칙을 처리한다. 삭제된 글의 필기는 보이지 않고 바꿀 수도 없다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see NoteService
 */
@Service
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class NoteServiceImpl implements NoteService {

    private final NoteRepository noteRepository;
    private final PostRepository postRepository;
    private final Clock clock;

    /**
     * 필기 처리에 필요한 저장소와 시계를 주입받는다.
     *
     * @param noteRepository 필기 저장소
     * @param postRepository 글 저장소
     * @param clock 시간 기준
     */
    public NoteServiceImpl(NoteRepository noteRepository, PostRepository postRepository, Clock clock) {
        this.noteRepository = noteRepository;
        this.postRepository = postRepository;
        this.clock = clock;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public List<NoteResponseDTO> list(String slug) {
        Post post = findLivePost(slug);
        return noteRepository.findByPostIdOrderByIdAsc(post.getId()).stream()
                .map(NoteResponseAssembler::toResponse)
                .toList();
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public NoteResponseDTO create(String slug, NoteCreateRequestDTO request) {
        Post post = lockLivePost(slug);
        String strokes = NoteStrokeCodec.encode(request.strokes());
        Note note = new Note(post.getId(), anchor(request.anchor()), request.tool(), request.color(),
                request.width(), strokes, now());
        return NoteResponseAssembler.toResponse(noteRepository.save(note));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public NoteResponseDTO update(String slug, Long id, NoteUpdateRequestDTO request) {
        Note note = findNote(slug, id);
        OffsetDateTime now = now();
        if (request.strokes() != null) {
            note.changeStrokes(NoteStrokeCodec.encode(request.strokes()), now);
        }
        if (request.anchor() != null) {
            note.moveTo(anchor(request.anchor()), now);
        }
        if (request.resolved() != null) {
            note.markResolved(request.resolved(), now);
        }
        return NoteResponseAssembler.toResponse(noteRepository.saveAndFlush(note));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void delete(String slug, Long id) {
        noteRepository.delete(findNote(slug, id));
    }

    private Post findLivePost(String slug) {
        return postRepository.findBySlug(slug)
                .filter(post -> !post.isDeleted())
                .orElseThrow(() -> ResearchApiException.notFound("글을 찾을 수 없습니다: " + slug));
    }

    /* 다른 글의 필기 번호로 접근하면 없는 것으로 본다 */
    private Note findNote(String slug, Long id) {
        Post post = lockLivePost(slug);
        return noteRepository.findByIdAndPostId(id, post.getId())
                .orElseThrow(() -> ResearchApiException.notFound("필기를 찾을 수 없습니다: " + id));
    }

    private Post lockLivePost(String slug) {
        return postRepository.findLockedBySlug(slug)
                .filter(post -> !post.isDeleted())
                .orElseThrow(() -> ResearchApiException.notFound("글을 찾을 수 없습니다: " + slug));
    }

    private static Note.Anchor anchor(NoteAnchorRequestDTO request) {
        return new Note.Anchor(request.blockIndex(), request.blockHash(), request.anchorX(), request.anchorY(),
                request.refWidth());
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }
}
