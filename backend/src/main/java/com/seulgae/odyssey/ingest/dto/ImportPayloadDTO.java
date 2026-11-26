package com.seulgae.odyssey.ingest.dto;

import java.util.List;

/**
 * ChatGPT 가 만들어 준 JSON 의 최상위 형식.
 * {"version": 1, "todos": [...], "studies": [...], "jobApplications": [...]}
 * 값 검증·코드 변환은 서비스에서 하므로 여기서는 문자열 그대로 받는다. (오류 메시지를 친절하게 만들기 위해)
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see com.seulgae.odyssey.ingest.service.impl.ImportPayloadParser
 */
public record ImportPayloadDTO(
        Integer version,
        List<TodoImportItemDTO> todos,
        List<StudyImportItemDTO> studies,
        List<JobImportItemDTO> jobApplications) {

    /**
     * todos 가 없으면 빈 목록으로 본다.
     *
     * @return 할 일 항목 목록
     */
    public List<TodoImportItemDTO> todosOrEmpty() {
        return todos == null ? List.of() : todos;
    }

    /**
     * studies 가 없으면 빈 목록으로 본다.
     *
     * @return 학습 항목 목록
     */
    public List<StudyImportItemDTO> studiesOrEmpty() {
        return studies == null ? List.of() : studies;
    }

    /**
     * jobApplications 가 없으면 빈 목록으로 본다.
     *
     * @return 지원 현황 항목 목록
     */
    public List<JobImportItemDTO> jobApplicationsOrEmpty() {
        return jobApplications == null ? List.of() : jobApplications;
    }

    /**
     * 세 종류를 합친 전체 항목 수.
     *
     * @return 항목 수
     */
    public int size() {
        return todosOrEmpty().size() + studiesOrEmpty().size() + jobApplicationsOrEmpty().size();
    }
}
