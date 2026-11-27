package com.seulgae.odyssey.book.entity;

/**
 * 문제 종류.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.entity.BookQuestion
 */
public enum QuestionType {
    /** 객관식: 보기 중 하나를 고른다. 앱이 바로 채점한다. */
    CHOICE,
    /** 서술형: 글로 답한다. GPT 채점 결과를 붙여넣어 점수를 저장한다. */
    ESSAY
}
