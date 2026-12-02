package com.seulgae.odyssey.incident.entity;

/**
 * 장애 과제 난이도. 마감일까지의 기간을 정한다.
 *
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see DevIncident
 */
public enum IncidentDifficulty {

    /** 원인 1곳, 증상이 뚜렷함 */
    EASY("쉬움", 3),
    /** 원인 1곳, 증상과 원인이 다른 계층 */
    NORMAL("보통", 5),
    /** 원인 2곳 */
    HARD("어려움", 7);

    private final String label;
    private final int days;

    IncidentDifficulty(String label, int days) {
        this.label = label;
        this.days = days;
    }

    public String label() {
        return label;
    }

    /**
     * 시작일부터 마감일까지의 날 수.
     *
     * @return 날 수
     */
    public int days() {
        return days;
    }
}
