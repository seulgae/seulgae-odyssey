package com.seulgae.odyssey.research.study.service;

import com.seulgae.odyssey.research.post.repository.Post;
import com.seulgae.odyssey.research.study.dto.response.QuestionResponseDTO;
import com.seulgae.odyssey.research.study.repository.Question;

/**
 * 문제 엔티티와 출처 글로 응답을 만든다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionResponseDTO
 */
public final class QuestionResponseAssembler {

    private QuestionResponseAssembler() {
    }

    /**
     * 응답을 만든다. 문제를 확인한 뒤 글 제목·본문이 바뀌었으면 stale 로 표시한다.
     *
     * @param q 문제
     * @param post 출처 글
     * @return 문제 응답
     */
    public static QuestionResponseDTO toResponse(Question q, Post post) {
        boolean stale = post.getContentChangedAt() != null && post.getContentChangedAt().isAfter(q.getPostCheckedAt());
        return new QuestionResponseDTO(q.getId(), post.getSlug(), post.getTitle(), post.getStatus(), post.getCategoryId(),
                q.getType(), q.getDifficulty(), q.getQuestion(), q.getChoices(), q.getAnswerIndex(),
                q.getChoiceExplanations(), q.getAcceptedAnswers(), q.getModelAnswer(), q.getRubric(),
                q.getExplanation(), q.getSourceQuote(), q.getSourceBlockIndex(), q.isHidden(), stale,
                q.getReviewStage(), q.getNextReviewOn(), q.isInWrongNote(), q.getCorrectStreak(), q.getLastResult(),
                q.getLastAttemptedAt(), q.getCreatedAt());
    }
}
