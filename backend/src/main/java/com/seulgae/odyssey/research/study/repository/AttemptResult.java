package com.seulgae.odyssey.research.study.repository;

import com.seulgae.odyssey.research.ResearchApiException;

/**
 * 문제 한 번 풀이의 결과(○ 맞음, △ 일부, × 틀림)이다. DB·API 에는 소문자 코드로 주고받는다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see "None"
 */
public enum AttemptResult {

    /** 맞음 */
    CORRECT("correct"),
    /** 일부 맞음 */
    PARTIAL("partial"),
    /** 틀림 */
    WRONG("wrong");

    private final String code;

    AttemptResult(String code) {
        this.code = code;
    }

    /**
     * DB·API 에 쓰는 코드를 반환한다.
     *
     * @return correct, partial, wrong 중 하나
     */
    public String code() {
        return code;
    }

    /**
     * 코드로 결과를 찾는다.
     *
     * @param code correct, partial, wrong 중 하나
     * @return 결과
     * @exception ResearchApiException 모르는 코드면 400
     */
    public static AttemptResult from(String code) {
        for (AttemptResult result : values()) {
            if (result.code.equals(code)) {
                return result;
            }
        }
        throw ResearchApiException.badRequest("결과는 correct, partial, wrong 중 하나여야 합니다.");
    }
}
