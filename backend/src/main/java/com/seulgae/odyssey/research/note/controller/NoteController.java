package com.seulgae.odyssey.research.note.controller;

import com.seulgae.odyssey.research.note.dto.request.NoteCreateRequestDTO;
import com.seulgae.odyssey.research.note.dto.request.NoteUpdateRequestDTO;
import com.seulgae.odyssey.research.note.dto.response.NoteResponseDTO;
import com.seulgae.odyssey.research.note.service.NoteService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RestController;

/**
 * 글 위 손글씨 필기 API 를 제공하는 REST 컨트롤러이다. 다른 /api 와 같이 로그인과 CSRF 토큰이 필요하다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see NoteService
 */
@RestController
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
@RequestMapping("/api/v1/research/lab/posts/{slug}/notes")
public class NoteController {

    private final NoteService noteService;

    /**
     * 필기 서비스를 주입받는다.
     *
     * @param noteService 필기 서비스
     */
    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    /**
     * 글의 필기 목록을 반환한다.
     *
     * @param slug 글 주소
     * @return 필기 목록
     */
    @GetMapping
    public List<NoteResponseDTO> list(@PathVariable String slug) {
        return noteService.list(slug);
    }

    /**
     * 글에 필기(획 묶음)를 추가한다.
     *
     * @param slug 글 주소
     * @param request 필기 내용
     * @return 저장한 필기
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponseDTO create(@PathVariable String slug, @Valid @RequestBody NoteCreateRequestDTO request) {
        return noteService.create(slug, request);
    }

    /**
     * 필기의 반영함 표시·획 목록·블록 위치를 바꾼다.
     *
     * @param slug 글 주소
     * @param id 필기 식별자
     * @param request 바꿀 내용
     * @return 수정한 필기
     */
    @PatchMapping("/{id}")
    public NoteResponseDTO update(@PathVariable String slug, @PathVariable Long id,
                                  @Valid @RequestBody NoteUpdateRequestDTO request) {
        return noteService.update(slug, id, request);
    }

    /**
     * 필기를 지운다.
     *
     * @param slug 글 주소
     * @param id 필기 식별자
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug, @PathVariable Long id) {
        noteService.delete(slug, id);
    }
}
