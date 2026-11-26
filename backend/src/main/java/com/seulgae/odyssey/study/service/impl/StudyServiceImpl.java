package com.seulgae.odyssey.study.service.impl;

import java.util.List;

import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.study.dto.StudyRequestDTO;
import com.seulgae.odyssey.study.dto.StudyViewDTO;
import com.seulgae.odyssey.study.entity.Study;
import com.seulgae.odyssey.study.repository.StudyRepository;
import com.seulgae.odyssey.study.service.StudyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 학습 진도 서비스 구현.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.study.service.StudyService
 */
@Service
@Transactional(readOnly = true)
public class StudyServiceImpl implements StudyService {

    private final StudyRepository studyRepository;

    public StudyServiceImpl(StudyRepository studyRepository) {
        this.studyRepository = studyRepository;
    }

    @Override
    public List<StudyViewDTO> findAll(Long memberId) {
        return studyRepository.findByMemberIdOrderByUpdatedAtDesc(memberId).stream()
                .map(StudyViewDTO::from).toList();
    }

    @Override
    @Transactional
    public StudyViewDTO create(Long memberId, StudyRequestDTO r) {
        Study study = new Study(memberId, r.title().strip(), r.category(), r.unit(), r.totalAmount(),
                r.currentAmountOrZero(), r.startDate(), r.targetDate(), r.memo());
        return StudyViewDTO.from(studyRepository.save(study));
    }

    @Override
    @Transactional
    public StudyViewDTO update(Long memberId, Long studyId, StudyRequestDTO r) {
        Study study = get(memberId, studyId);
        study.update(r.title().strip(), r.category(), r.unit(), r.totalAmount(), r.currentAmountOrZero(),
                r.startDate(), r.targetDate(), r.memo());
        return StudyViewDTO.from(study);
    }

    @Override
    @Transactional
    public StudyViewDTO changeProgress(Long memberId, Long studyId, int currentAmount) {
        Study study = get(memberId, studyId);
        study.changeProgress(currentAmount);
        return StudyViewDTO.from(study);
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long studyId) {
        studyRepository.delete(get(memberId, studyId));
    }

    private Study get(Long memberId, Long studyId) {
        return studyRepository.findByIdAndMemberId(studyId, memberId)
                .orElseThrow(() -> new NotFoundException("학습 항목을 찾을 수 없습니다."));
    }
}
