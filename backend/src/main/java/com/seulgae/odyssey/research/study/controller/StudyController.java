package com.seulgae.odyssey.research.study.controller;

import com.seulgae.odyssey.research.study.dto.request.AttemptRequestDTO;
import com.seulgae.odyssey.research.study.dto.response.QuestionResponseDTO;
import com.seulgae.odyssey.research.study.dto.response.StudySummaryResponseDTO;
import com.seulgae.odyssey.research.study.dto.response.WrongNoteItemResponseDTO;
import com.seulgae.odyssey.research.study.service.StudyService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RestController;

/**
 * 학습실 풀이 API 이다. 홈 요약, 풀 문제, 풀이 기록, 오답 노트를 제공한다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see StudyService
 */
@RestController
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class StudyController {

    private final StudyService studyService;

    /**
     * 학습실 업무를 받아 만든다.
     *
     * @param studyService 학습실 업무
     */
    public StudyController(StudyService studyService) {
        this.studyService = studyService;
    }

    /**
     * 홈 요약을 가져온다.
     *
     * @param category 카테고리 식별자(없으면 전체)
     * @return 요약
     */
    @GetMapping("/api/v1/research/lab/study/summary")
    public StudySummaryResponseDTO summary(@RequestParam(required = false) String category) {
        return studyService.summary(category);
    }

    /**
     * 풀 문제를 가져온다.
     *
     * @param mode due, wrong, new, mix, post 중 하나
     * @param post post 모드의 글 주소
     * @param category 카테고리 식별자
     * @param limit 최대 개수(기본·최대 20)
     * @return 문제 목록
     */
    @GetMapping("/api/v1/research/lab/study/questions")
    public List<QuestionResponseDTO> questions(@RequestParam String mode,
                                               @RequestParam(required = false) String post,
                                               @RequestParam(required = false) String category,
                                               @RequestParam(required = false) Integer limit) {
        return studyService.queue(mode, post, category, limit);
    }

    /**
     * 풀이 결과를 기록한다.
     *
     * @param id 문제 식별자
     * @param request 결과와 낸 답
     * @return 갱신된 문제
     */
    @PostMapping("/api/v1/research/lab/questions/{id}/attempts")
    public QuestionResponseDTO attempt(@PathVariable Long id, @Valid @RequestBody AttemptRequestDTO request) {
        return studyService.recordAttempt(id, request);
    }

    /**
     * 오답 노트를 가져온다.
     *
     * @return 오답 노트
     */
    @GetMapping("/api/v1/research/lab/study/wrong")
    public List<WrongNoteItemResponseDTO> wrong() {
        return studyService.wrongNote();
    }
}
