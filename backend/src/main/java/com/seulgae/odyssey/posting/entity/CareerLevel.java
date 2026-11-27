package com.seulgae.odyssey.posting.entity;

/**
 * 채용 공고 경력 구분.
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.entity.JobPosting
 */
public enum CareerLevel {
    /** 신입 */
    NEW("신입"),
    /** 1~3년 */
    JUNIOR("1~3년"),
    /** 3~5년 */
    MID("3~5년"),
    /** 5년 이상 */
    SENIOR("5년 이상"),
    /** 경력 무관 */
    ANY("무관");

    private final String label;

    CareerLevel(String label) {
        this.label = label;
    }

    /**
     * 화면·프롬프트에 쓰는 한국어 이름.
     *
     * @return 예: "1~3년"
     */
    public String label() {
        return label;
    }
}
