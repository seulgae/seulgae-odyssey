package com.seulgae.odyssey.ingest.dto;

/**
 * 붙여넣기 대상 화면(= 저장될 테이블). 화면마다 전용 프롬프트를 쓴다.
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see "resources/prompts"
 */
public enum ImportTarget {
    TODO("할 일", "todos", "prompts/todo.md"),
    DEVELOPMENT("개발 과제", "todos", "prompts/todo.md"),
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

    /**
     * 화면 이름.
     *
     * @return 예) "할 일"
     */
    public String label() {
        return label;
    }

    /**
     * 붙여넣기 JSON 에서 이 화면이 쓰는 키.
     *
     * @return 예) "todos"
     */
    public String jsonKey() {
        return jsonKey;
    }

    /**
     * 전용 프롬프트 파일 위치 (classpath).
     *
     * @return 예) "prompts/todo.md"
     */
    public String promptPath() {
        return promptPath;
    }
}
