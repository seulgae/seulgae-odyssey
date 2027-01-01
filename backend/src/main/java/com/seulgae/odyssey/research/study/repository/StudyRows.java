package com.seulgae.odyssey.research.study.repository;

/**
 * 학습실 집계 쿼리의 결과 모양(네이티브 쿼리 프로젝션)이다. 합계는 DB 에 따라 정수 형이 달라 Number 로 받는다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionRepository
 * @see QuestionAttemptRepository
 */
public final class StudyRows {

    private StudyRows() {
    }

    /** 홈 네 숫자(복습할 것, 오답 노트, 새 문제, 확인 필요) */
    public interface Counts {
        /** @return 오늘까지 복습할 문제 수 */
        Number getDue();

        /** @return 오답 노트 문제 수 */
        Number getWrong();

        /** @return 아직 안 푼 문제 수 */
        Number getFresh();

        /** @return 글이 바뀌어 확인이 필요한 문제 수 */
        Number getStale();
    }

    /** 글별 문제 묶음 한 줄 */
    public interface Set {
        /** @return 글 주소 */
        String getSlug();

        /** @return 글 제목 */
        String getTitle();

        /** @return 글 정리 상태 */
        String getStatus();

        /** @return 카테고리 식별자 */
        String getCategoryId();

        /** @return 문제 수 */
        Number getCount();

        /** @return 오늘까지 복습할 문제 수 */
        Number getDue();

        /** @return 맞음 기록 수 */
        Number getCorrect();

        /** @return 일부 맞음 기록 수 */
        Number getPartial();

        /** @return 전체 기록 수 */
        Number getAttempts();
    }

    /** 기간 안의 풀이 기록 수 */
    public interface Tally {
        /** @return 전체 기록 수 */
        Number getTotal();

        /** @return 맞음 수 */
        Number getCorrect();

        /** @return 일부 맞음 수 */
        Number getPartial();
    }

    /** 오답 노트 한 문제의 기록 요약 */
    public interface WrongStats {
        /** @return 문제 식별자 */
        Number getQuestionId();

        /** @return 틀림·일부 맞음 기록 수 */
        Number getWrongCount();

        /** @return 마지막으로 낸 답 */
        String getLastAnswer();
    }
}
