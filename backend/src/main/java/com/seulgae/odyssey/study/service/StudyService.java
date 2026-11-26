package com.seulgae.odyssey.study.service;

import java.util.List;

import com.seulgae.odyssey.study.dto.StudyRequestDTO;
import com.seulgae.odyssey.study.dto.StudyViewDTO;

/** 모든 메서드는 memberId 범위 안에서만 동작한다. 남의 항목이면 NotFoundException */
public interface StudyService {

    List<StudyViewDTO> findAll(Long memberId);

    StudyViewDTO create(Long memberId, StudyRequestDTO request);

    StudyViewDTO update(Long memberId, Long studyId, StudyRequestDTO request);

    StudyViewDTO changeProgress(Long memberId, Long studyId, int currentAmount);

    void delete(Long memberId, Long studyId);
}
