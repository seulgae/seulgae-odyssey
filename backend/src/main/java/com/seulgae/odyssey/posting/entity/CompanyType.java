package com.seulgae.odyssey.posting.entity;

/**
 * 기업 형태.
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.entity.JobPosting
 */
public enum CompanyType {
    /** 대기업 */
    LARGE("대기업"),
    /** 중견기업 */
    MIDSIZE("중견"),
    /** 중소기업 */
    SMALL("중소"),
    /** 스타트업 */
    STARTUP("스타트업"),
    /** 공기업·공공기관 */
    PUBLIC("공기업"),
    /** 외국계 */
    FOREIGN("외국계");

    private final String label;

    CompanyType(String label) {
        this.label = label;
    }

    /**
     * 화면·프롬프트에 쓰는 한국어 이름.
     *
     * @return 예: "스타트업"
     */
    public String label() {
        return label;
    }
}
