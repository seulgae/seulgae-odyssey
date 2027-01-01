package com.seulgae.odyssey.research.note.service;

import com.seulgae.odyssey.research.note.dto.response.NoteResponseDTO;
import com.seulgae.odyssey.research.note.repository.Note;

/**
 * 필기 엔티티를 HTTP 응답 DTO로 조립한다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see NoteResponseDTO
 */
public final class NoteResponseAssembler {

    private NoteResponseAssembler() {
    }

    /**
     * 필기를 응답 DTO로 바꾼다.
     *
     * @param note 필기 엔티티
     * @return 응답 DTO
     */
    public static NoteResponseDTO toResponse(Note note) {
        return NoteResponseDTO.builder()
                .id(note.getId())
                .blockIndex(note.getBlockIndex())
                .blockHash(note.getBlockHash())
                .anchorX(note.getAnchorX())
                .anchorY(note.getAnchorY())
                .refWidth(note.getRefWidth())
                .tool(note.getTool())
                .color(note.getColor())
                .width(note.getWidth())
                .strokes(note.getStrokes())
                .resolved(note.isResolved())
                .createdAt(note.getCreatedAt())
                .updatedAt(note.getUpdatedAt())
                .build();
    }
}
