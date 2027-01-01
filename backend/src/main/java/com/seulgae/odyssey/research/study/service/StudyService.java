package com.seulgae.odyssey.research.study.service;

import com.seulgae.odyssey.research.study.dto.request.AttemptRequestDTO;
import com.seulgae.odyssey.research.study.dto.response.QuestionResponseDTO;
import com.seulgae.odyssey.research.study.dto.response.StudySummaryResponseDTO;
import com.seulgae.odyssey.research.study.dto.response.WrongNoteItemResponseDTO;
import java.util.List;

/**
 * 학습실 풀이 업무이다. 홈 요약, 풀 문제 고르기, 풀이 기록, 오답 노트를 맡는다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see com.seulgae.odyssey.research.study.service.impl.StudyServiceImpl
 */
public interface StudyService {

    /** 한 번에 주는 문제 최대 개수 */
    int MAX_QUEUE = 20;

    /**
     * 홈 요약을 만든다. 카테고리는 숫자·이번 주 기록·묶음을 좁히고 연속 학습일은 좁히지 않는다.
     *
     * @param category 카테고리 식별자(비면 전체)
     * @return 요약
     */
    StudySummaryResponseDTO summary(String category);

    /**
     * 풀 문제를 고른다.
     *
     * @param mode due, wrong, new, mix, post 중 하나
     * @param post post 모드의 글 주소
     * @param category 카테고리 식별자(비면 전체, post 모드는 무시)
     * @param limit 최대 개수(기본·최대 20, post 모드는 제한 없음)
     * @return 문제 목록
     */
    List<QuestionResponseDTO> queue(String mode, String post, String category, Integer limit);

    /**
     * 풀이 결과를 기록하고 복습 규칙을 적용한다.
     *
     * @param id 문제 식별자
     * @param request 결과와 낸 답
     * @return 갱신된 문제
     */
    QuestionResponseDTO recordAttempt(Long id, AttemptRequestDTO request);

    /**
     * 오답 노트를 최근에 푼 것부터 가져온다.
     *
     * @return 오답 노트
     */
    List<WrongNoteItemResponseDTO> wrongNote();
}
