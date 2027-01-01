package com.seulgae.odyssey.research.study.service;

import com.seulgae.odyssey.research.study.dto.request.QuestionBatchRequestDTO;
import com.seulgae.odyssey.research.study.dto.request.QuestionPatchRequestDTO;
import com.seulgae.odyssey.research.study.dto.request.QuestionRequestDTO;
import com.seulgae.odyssey.research.study.dto.response.QuestionResponseDTO;
import java.util.List;

/**
 * 학습실 문제 저장·고치기·숨기기·지우기 업무이다. 삭제된 글의 문제는 없는 것으로 본다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see com.seulgae.odyssey.research.study.service.impl.QuestionServiceImpl
 */
public interface QuestionService {

    /**
     * 한 글의 문제를 모두(숨긴 것 포함) 가져온다.
     *
     * @param slug 글 주소
     * @return 문제 목록
     */
    List<QuestionResponseDTO> listForPost(String slug);

    /**
     * 한 글에 문제 여러 개를 저장한다. 하나라도 틀리면 아무것도 저장하지 않는다.
     *
     * @param slug 글 주소
     * @param request 문제 목록
     * @return 저장한 문제
     */
    List<QuestionResponseDTO> createAll(String slug, QuestionBatchRequestDTO request);

    /**
     * 문제 내용을 고친다. 복습 상태는 그대로 둔다.
     *
     * @param id 문제 식별자
     * @param request 새 내용
     * @return 고친 문제
     */
    QuestionResponseDTO update(Long id, QuestionRequestDTO request);

    /**
     * 숨김·오답 노트 빼기·확인 표시만 바꾼다.
     *
     * @param id 문제 식별자
     * @param request 바꿀 칸
     * @return 바뀐 문제
     */
    QuestionResponseDTO patch(Long id, QuestionPatchRequestDTO request);

    /**
     * 문제와 그 풀이 기록을 지운다.
     *
     * @param id 문제 식별자
     */
    void delete(Long id);

    /**
     * 한 글의 문제(문제집)를 풀이 기록과 함께 모두 지운다.
     *
     * @param slug 글 주소
     * @return 지운 문제 수
     * @version 1.1, 문제집 선택 삭제
     */
    int deleteAllForPost(String slug);
}
