package com.seulgae.odyssey.ingest.dto;

/**
 * 붙여넣기 대상 화면(= 저장될 테이블). 화면마다 전용 프롬프트를 쓴다.
 */
public enum ImportTarget {
    TODO("할 일", "todos", "prompts/todo.md"),
    STUDY("학습 진도", "studies", "prompts/study.md"),
    JOB_APPLICATION("회사 지원 현황", "jobApplications", "prompts/job-application.md");

    private final String label;
    private final String jsonKey;
    private final String promptPath;

    ImportTarget(String label, String jsonKey, String promptPath) {
        this.label = label;
        this.jsonKey = jsonKey;
        this.promptPath = promptPath;
    }

    public String label() {
        return label;
    }

    public String jsonKey() {
        return jsonKey;
    }

    public String promptPath() {
        return promptPath;
    }
}
