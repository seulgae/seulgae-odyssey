package com.seulgae.odyssey.study.service;

import java.util.List;

import com.seulgae.odyssey.study.dto.StudyBulkDeleteResultDTO;
import com.seulgae.odyssey.study.dto.StudyRequestDTO;
import com.seulgae.odyssey.study.dto.StudyViewDTO;

/**
 * 학습 진도 서비스.
 * 모든 메서드는 memberId 범위 안에서만 동작한다.
 *
 * @author seulgae
 * @version 1.1, 선택 삭제·구독 취소
 * @see com.seulgae.odyssey.study.service.impl.StudyServiceImpl
 */
public interface StudyService {

    /**
     * 로그인 회원의 학습 목록을 조회한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 학습 목록
     */
    List<StudyViewDTO> findAll(Long memberId);

    /**
     * 학습 항목을 추가한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param request (StudyRequestDTO) 학습 내용
     * @return 추가된 학습
     */
    StudyViewDTO create(Long memberId, StudyRequestDTO request);

    /**
     * 학습 항목을 수정한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param studyId (Long) 학습 ID
     * @param request (StudyRequestDTO) 수정 내용
     * @return 수정된 학습
     * @exception com.seulgae.odyssey.global.error.NotFoundException 학습 항목이 없거나 다른 회원의 것일 때
     */
    StudyViewDTO update(Long memberId, Long studyId, StudyRequestDTO request);

    /**
     * 진도만 바꾼다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param studyId (Long) 학습 ID
     * @param currentAmount (int) 새 진도 (누적값)
     * @return 변경된 학습
     * @exception com.seulgae.odyssey.global.error.NotFoundException 학습 항목이 없거나 다른 회원의 것일 때
     */
    StudyViewDTO changeProgress(Long memberId, Long studyId, int currentAmount);

    /**
     * 학습 항목을 삭제한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param studyId (Long) 학습 ID
     * @exception com.seulgae.odyssey.global.error.NotFoundException 학습 항목이 없거나 다른 회원의 것일 때
     */
    void delete(Long memberId, Long studyId);

    /**
     * 고른 학습을 한 번에 지운다. 문제집에 연결된 항목은 구독 취소로 처리해
     * 그 문제집의 내 답안·채점 결과·메모·오답 노트까지 함께 지운다. 내 것이 아닌 ID 는 무시한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param ids (List&lt;Long&gt;) 학습 ID 목록
     * @return 지운 수와 그중 구독 취소 수
     */
    StudyBulkDeleteResultDTO deleteSelected(Long memberId, List<Long> ids);
}
