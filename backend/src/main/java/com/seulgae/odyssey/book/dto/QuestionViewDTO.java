package com.seulgae.odyssey.book.dto;

import java.util.List;

import com.seulgae.odyssey.book.entity.BookAnswer;
import com.seulgae.odyssey.book.entity.BookQuestion;
import com.seulgae.odyssey.book.entity.QuestionType;

/**
 * 화면에 보여 줄 문제 하나. 정답·모범답안도 함께 보내고, 화면에서 "답 보기"를 누를 때 보여 준다.
 *
 * @param id (Long) 문제 ID
 * @param seq (int) 책 전체 순번
 * @param type (QuestionType) 객관식 / 서술형
 * @param question (String) 질문
 * @param options (List&lt;String&gt;) 객관식 보기
 * @param answerNo (Integer) 객관식 정답 번호 (1부터)
 * @param modelAnswer (String) 서술형 모범답안
 * @param criteria (List&lt;String&gt;) 서술형 채점 기준
 * @param explanation (String) 해설
 * @param myAnswer (MyAnswerDTO) 내 답안 (없으면 null)
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.dto.ChapterViewDTO
 */
public record QuestionViewDTO(Long id, int seq, QuestionType type, String question, List<String> options,
                              Integer answerNo, String modelAnswer, List<String> criteria, String explanation,
                              MyAnswerDTO myAnswer) {

    /**
     * 문제와 내 답안을 합친다.
     *
     * @param q (BookQuestion) 문제
     * @param answer (BookAnswer) 내 답안 (없으면 null)
     * @return 화면용 문제
     */
    public static QuestionViewDTO of(BookQuestion q, BookAnswer answer) {
        return new QuestionViewDTO(q.getId(), q.getSeq(), q.getType(), q.getQuestion(), q.options(),
                q.getAnswerNo(), q.getModelAnswer(), q.criteria(), q.getExplanation(), MyAnswerDTO.from(answer));
    }
}
