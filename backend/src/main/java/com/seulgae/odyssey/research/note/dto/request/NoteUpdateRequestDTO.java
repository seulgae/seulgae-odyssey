package com.seulgae.odyssey.research.note.dto.request;

import com.seulgae.odyssey.research.note.dto.request.NoteCreateRequestDTO.NoteAnchorRequestDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 필기 부분 수정 요청 본문을 전달한다. 값이 있는 항목만 바꾼다.
 *
 * @param resolved 반영함 표시(바꾸지 않으면 null)
 * @param strokes 새 획 목록(바꾸지 않으면 null)
 * @param anchor 다시 고정할 블록 위치(바꾸지 않으면 null)
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see NoteCreateRequestDTO
 */
public record NoteUpdateRequestDTO(
        Boolean resolved,
        @Size(min = 1, max = NoteCreateRequestDTO.MAX_STROKES) List<List<List<Double>>> strokes,
        @Valid NoteAnchorRequestDTO anchor) {
}
