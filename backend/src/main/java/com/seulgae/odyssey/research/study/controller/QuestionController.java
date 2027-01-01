package com.seulgae.odyssey.research.study.controller;

import com.seulgae.odyssey.research.study.dto.request.QuestionBatchRequestDTO;
import com.seulgae.odyssey.research.study.dto.request.QuestionPatchRequestDTO;
import com.seulgae.odyssey.research.study.dto.request.QuestionRequestDTO;
import com.seulgae.odyssey.research.study.dto.response.QuestionResponseDTO;
import com.seulgae.odyssey.research.study.service.QuestionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RestController;

/**
 * 학습실 문제 API 이다. 글별 목록·여러 개 저장과 문제 하나 고치기·숨기기·지우기를 제공한다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionService
 */
@RestController
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class QuestionController {

    private final QuestionService questionService;

    /**
     * 문제 업무를 받아 만든다.
     *
     * @param questionService 문제 업무
     */
    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    /**
     * 한 글의 문제를 모두 가져온다.
     *
     * @param slug 글 주소
     * @return 문제 목록
     */
    @GetMapping("/api/v1/research/lab/posts/{slug}/questions")
    public List<QuestionResponseDTO> list(@PathVariable String slug) {
        return questionService.listForPost(slug);
    }

    /**
     * 한 글에 문제 여러 개를 저장한다.
     *
     * @param slug 글 주소
     * @param request 문제 목록
     * @return 저장한 문제
     */
    @PostMapping("/api/v1/research/lab/posts/{slug}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public List<QuestionResponseDTO> create(@PathVariable String slug, @Valid @RequestBody QuestionBatchRequestDTO request) {
        return questionService.createAll(slug, request);
    }

    /**
     * 문제 내용을 고친다.
     *
     * @param id 문제 식별자
     * @param request 새 내용
     * @return 고친 문제
     */
    @PutMapping("/api/v1/research/lab/questions/{id}")
    public QuestionResponseDTO update(@PathVariable Long id, @RequestBody QuestionRequestDTO request) {
        return questionService.update(id, request);
    }

    /**
     * 숨김·오답 노트 빼기·확인 표시를 바꾼다.
     *
     * @param id 문제 식별자
     * @param request 바꿀 칸
     * @return 바뀐 문제
     */
    @PatchMapping("/api/v1/research/lab/questions/{id}")
    public QuestionResponseDTO patch(@PathVariable Long id, @RequestBody QuestionPatchRequestDTO request) {
        return questionService.patch(id, request);
    }

    /**
     * 문제를 지운다.
     *
     * @param id 문제 식별자
     */
    @DeleteMapping("/api/v1/research/lab/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        questionService.delete(id);
    }

    /**
     * 한 글의 문제집(문제 전체와 풀이 기록)을 지운다. 학습실 홈의 선택 삭제가 문제집마다 부른다.
     *
     * @param slug 글 주소
     * @version 1.1, 문제집 선택 삭제
     */
    @DeleteMapping("/api/v1/research/lab/posts/{slug}/questions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAll(@PathVariable String slug) {
        questionService.deleteAllForPost(slug);
    }
}
