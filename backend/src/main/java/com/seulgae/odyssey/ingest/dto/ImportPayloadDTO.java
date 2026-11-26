package com.seulgae.odyssey.ingest.dto;

import java.util.List;

/**
 * ChatGPT 가 만들어 준 JSON 의 최상위 형식.
 * {"version": 1, "todos": [...], "studies": [...], "jobApplications": [...]}
 * 값 검증·코드 변환은 서비스에서 하므로 여기서는 문자열 그대로 받는다. (오류 메시지를 친절하게 만들기 위해)
 */
public record ImportPayloadDTO(
        Integer version,
        List<TodoImportItemDTO> todos,
        List<StudyImportItemDTO> studies,
        List<JobImportItemDTO> jobApplications) {

    public List<TodoImportItemDTO> todosOrEmpty() {
        return todos == null ? List.of() : todos;
    }

    public List<StudyImportItemDTO> studiesOrEmpty() {
        return studies == null ? List.of() : studies;
    }

    public List<JobImportItemDTO> jobApplicationsOrEmpty() {
        return jobApplications == null ? List.of() : jobApplications;
    }

    public int size() {
        return todosOrEmpty().size() + studiesOrEmpty().size() + jobApplicationsOrEmpty().size();
    }
}
