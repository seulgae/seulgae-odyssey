package com.seulgae.odyssey.research.note.service;

import com.seulgae.odyssey.research.note.dto.request.NoteCreateRequestDTO;
import com.seulgae.odyssey.research.note.dto.request.NoteUpdateRequestDTO;
import com.seulgae.odyssey.research.note.dto.response.NoteResponseDTO;
import java.util.List;

/**
 * 글 위 손글씨 필기의 조회·작성·수정·삭제 기능을 정의한다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see "None"
 */
public interface NoteService {

    /**
     * 글의 필기를 쓴 순서대로 조회한다.
     *
     * @param slug 글 주소
     * @return 필기 목록
     * @exception com.seulgae.odyssey.research.ResearchApiException 글이 없거나 삭제된 경우 404
     */
    List<NoteResponseDTO> list(String slug);

    /**
     * 글에 필기(획 묶음)를 추가한다.
     *
     * @param slug 글 주소
     * @param request 필기 내용
     * @return 저장한 필기
     * @exception com.seulgae.odyssey.research.ResearchApiException 글이 없으면 404, 획 좌표가 잘못되면 400
     */
    NoteResponseDTO create(String slug, NoteCreateRequestDTO request);

    /**
     * 필기의 반영함 표시·획 목록·블록 위치 중 값이 온 것만 바꾼다.
     *
     * @param slug 글 주소
     * @param id 필기 식별자
     * @param request 바꿀 내용
     * @return 수정한 필기
     * @exception com.seulgae.odyssey.research.ResearchApiException 글이나 필기가 없으면 404, 획 좌표가 잘못되면 400
     */
    NoteResponseDTO update(String slug, Long id, NoteUpdateRequestDTO request);

    /**
     * 필기를 지운다.
     *
     * @param slug 글 주소
     * @param id 필기 식별자
     * @exception com.seulgae.odyssey.research.ResearchApiException 글이나 필기가 없으면 404
     */
    void delete(String slug, Long id);
}
