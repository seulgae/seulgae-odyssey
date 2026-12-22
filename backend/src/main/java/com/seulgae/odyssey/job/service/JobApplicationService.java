package com.seulgae.odyssey.job.service;

import java.util.List;

import com.seulgae.odyssey.job.dto.JobApplicationRequestDTO;
import com.seulgae.odyssey.job.dto.JobApplicationViewDTO;
import com.seulgae.odyssey.job.dto.JobPostingUpdatesDTO;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;

/**
 * 회사 지원 현황 서비스.
 * 모든 메서드는 memberId 범위 안에서만 동작한다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.job.service.impl.JobApplicationServiceImpl
 */
public interface JobApplicationService {

    /**
     * 로그인 회원의 지원 현황 목록을 조회한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 지원 현황 목록
     */
    List<JobApplicationViewDTO> findAll(Long memberId);

    /**
     * 지원 내역을 추가한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param request (JobApplicationRequestDTO) 지원 내용
     * @return 추가된 지원 내역
     */
    JobApplicationViewDTO create(Long memberId, JobApplicationRequestDTO request);

    /**
     * 지원 내역을 수정한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param jobApplicationId (Long) 지원 내역 ID
     * @param request (JobApplicationRequestDTO) 수정 내용
     * @return 수정된 지원 내역
     * @exception com.seulgae.odyssey.global.error.NotFoundException 지원 내역이 없거나 다른 회원의 것일 때
     */
    JobApplicationViewDTO update(Long memberId, Long jobApplicationId, JobApplicationRequestDTO request);

    /** 한 회원의 지원 내역에 공고 정보 변경을 일괄 반영한다. */
    void updatePostings(Long memberId, List<JobPostingUpdatesDTO.Update> updates);

    /**
     * 진행 단계만 바꾼다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param jobApplicationId (Long) 지원 내역 ID
     * @param status (JobApplicationStatus) 새 단계
     * @return 변경된 지원 내역
     * @exception com.seulgae.odyssey.global.error.NotFoundException 지원 내역이 없거나 다른 회원의 것일 때
     */
    JobApplicationViewDTO changeStatus(Long memberId, Long jobApplicationId, JobApplicationStatus status);

    /**
     * 지원 내역을 삭제한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param jobApplicationId (Long) 지원 내역 ID
     * @exception com.seulgae.odyssey.global.error.NotFoundException 지원 내역이 없거나 다른 회원의 것일 때
     */
    void delete(Long memberId, Long jobApplicationId);
}
