package com.seulgae.odyssey.study.service.impl;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.book.service.BookSubscriptionService;
import com.seulgae.odyssey.global.error.ConflictException;
import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.study.dto.StudyBulkDeleteResultDTO;
import com.seulgae.odyssey.study.dto.StudyRequestDTO;
import com.seulgae.odyssey.study.dto.StudyViewDTO;
import com.seulgae.odyssey.study.entity.Study;
import com.seulgae.odyssey.study.repository.StudyRepository;
import com.seulgae.odyssey.study.service.StudyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 학습 진도 서비스 구현.
 * 문제집을 구독해 생긴 항목은 분량·진도·단위를 직접 바꿀 수 없고, 지우면 구독이 취소된다.
 *
 * @author seulgae
 * @version 1.3, 선택 삭제·구독 취소
 * @see com.seulgae.odyssey.study.service.StudyService
 */
@Service
@Transactional(readOnly = true)
public class StudyServiceImpl implements StudyService {

    private final StudyRepository studyRepository;
    private final BookSubscriptionService bookSubscriptionService;

    public StudyServiceImpl(StudyRepository studyRepository, BookSubscriptionService bookSubscriptionService) {
        this.studyRepository = studyRepository;
        this.bookSubscriptionService = bookSubscriptionService;
    }

    @Override
    public List<StudyViewDTO> findAll(Long memberId) {
        Map<Long, Long> books = bookSubscriptionService.bookIdsByStudy(memberId);
        return studyRepository.findByMemberIdOrderByCreatedAtAscIdAsc(memberId).stream()
                .map(study -> StudyViewDTO.from(study, books.get(study.getId()))).toList();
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
        Long bookId = bookSubscriptionService.bookIdsByStudy(memberId).get(studyId);
        if (bookId != null) {
            // 문제집 항목: 분량·진도·단위는 제출 기록으로 정해지므로 그대로 둔다
            study.update(r.title().strip(), r.category(), study.getUnit(), study.getTotalAmount(),
                    study.getCurrentAmount(), r.startDate(), r.targetDate(), r.memo());
        } else {
            study.update(r.title().strip(), r.category(), r.unit(), r.totalAmount(), r.currentAmountOrZero(),
                    r.startDate(), r.targetDate(), r.memo());
        }
        return StudyViewDTO.from(study, bookId);
    }

    @Override
    @Transactional
    public StudyViewDTO changeProgress(Long memberId, Long studyId, int currentAmount) {
        Study study = get(memberId, studyId);
        if (bookSubscriptionService.bookIdsByStudy(memberId).containsKey(studyId)) {
            throw new ConflictException("문제집 진도는 문제를 풀면 자동으로 바뀝니다.");
        }
        study.changeProgress(currentAmount);
        return StudyViewDTO.from(study);
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long studyId) {
        Study study = get(memberId, studyId);
        if (!bookSubscriptionService.unsubscribeByStudy(memberId, studyId)) {
            studyRepository.delete(study);
        }
    }

    @Override
    @Transactional
    public StudyBulkDeleteResultDTO deleteSelected(Long memberId, List<Long> ids) {
        int deleted = 0;
        int unsubscribed = 0;
        for (Long id : new LinkedHashSet<>(ids)) {
            Study study = studyRepository.findByIdAndMemberId(id, memberId).orElse(null);
            if (study == null) {
                continue;
            }
            if (bookSubscriptionService.unsubscribeByStudy(memberId, id)) {
                unsubscribed++;
            } else {
                studyRepository.delete(study);
            }
            deleted++;
        }
        return new StudyBulkDeleteResultDTO(deleted, unsubscribed);
    }

    private Study get(Long memberId, Long studyId) {
        return studyRepository.findByIdAndMemberId(studyId, memberId)
                .orElseThrow(() -> new NotFoundException("학습 항목을 찾을 수 없습니다."));
    }
}
