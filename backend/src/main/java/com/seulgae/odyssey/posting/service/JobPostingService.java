package com.seulgae.odyssey.posting.service;

import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.posting.dto.JobFilterDTO;
import com.seulgae.odyssey.posting.dto.JobPostingCardDTO;
import com.seulgae.odyssey.posting.dto.JobPostingDeadlineDTO;
import com.seulgae.odyssey.posting.dto.JobPostingImportResultDTO;
import com.seulgae.odyssey.posting.dto.JobPostingPageDTO;
import com.seulgae.odyssey.posting.dto.JobPostingPreviewDTO;
import com.seulgae.odyssey.posting.dto.PromptResultDTO;

/**
 * 채용 공고(공용): 검색 조건 → GPT 프롬프트, 붙여넣기 등록, 목록, 회사 지원 현황 등록.
 *
 * @author seulgae
 * @version 1.0, 채용 공고 한 페이지에 10건 표시
 * @see com.seulgae.odyssey.posting.service.impl.JobPostingServiceImpl
 */
public interface JobPostingService {

    /** 목록 한 페이지의 공고 수 */
    int PAGE_SIZE = 10;
    /** 프롬프트에 넣는 "이미 있는 공고" 최대 수 */
    int EXCLUDE_LIMIT = 50;

    /**
     * 내가 마지막으로 쓴 프롬프트 조건.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 조건 (없으면 빈 조건)
     */
    JobFilterDTO loadFilter(Long memberId);

    /**
     * 조건으로 GPT 프롬프트를 만들고, 조건을 내 마지막 조건으로 저장한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param filter (JobFilterDTO) 검색 조건
     * @return 프롬프트
     */
    PromptResultDTO prompt(Long memberId, JobFilterDTO filter);

    /**
     * GPT 결과를 읽어 신규·중복·오류를 보여 준다. 저장하지 않는다.
     *
     * @param rawText (String) GPT 답변 원문
     * @return 미리보기
     */
    JobPostingPreviewDTO preview(String rawText);

    /**
     * GPT 결과 중 신규 공고만 등록한다. 중복·오류 항목은 건너뛴다.
     *
     * @param memberId (Long) 등록하는 회원 ID
     * @param rawText (String) GPT 답변 원문
     * @return 등록 결과
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 등록할 공고 없이 오류만 있을 때
     */
    JobPostingImportResultDTO importPostings(Long memberId, String rawText);

    /**
     * 공고 목록 (10건씩).
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param filter (JobFilterDTO) 목록 조건
     * @param q (String) 검색어
     * @param includeClosed (boolean) 마감 지난 공고도 볼지
     * @param sort (String) deadline / latest / rating
     * @param page (int) 페이지 (0부터)
     * @return 한 페이지
     * @exception IllegalArgumentException sort 값이 잘못됐을 때
     */
    JobPostingPageDTO list(Long memberId, JobFilterDTO filter, String q, boolean includeClosed, String sort, int page);

    /**
     * 지정한 날짜가 속한 달에 마감하는 등록 공고를 조회한다.
     *
     * @param monthStart 표시할 달의 기준일
     * @return 채용 공고 마감 요약
     */
    List<JobPostingDeadlineDTO> deadlines(LocalDate monthStart);

    /**
     * 공고를 지운다. (등록자만) 연결된 지원 현황은 남고 연결만 끊긴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param postingId (Long) 공고 ID
     * @exception com.seulgae.odyssey.global.error.ForbiddenException 등록자가 아닐 때
     */
    void delete(Long memberId, Long postingId);

    /**
     * 공고를 내 회사 지원 현황에 등록한다. 같은 링크로 직접 넣은 행이 있으면 그 행을 연결하고,
     * 그 행의 진행 단계는 바꾸지 않는다. (관심 → 지원 완료만 반영)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param postingId (Long) 공고 ID
     * @param status (JobApplicationStatus) 관심 또는 지원 완료
     * @return 등록 후 카드
     * @exception com.seulgae.odyssey.global.error.ConflictException 이미 등록했을 때
     */
    JobPostingCardDTO apply(Long memberId, Long postingId, JobApplicationStatus status);

    /**
     * 체크를 푼다. 직접 넣어 둔 기록이면 연결만 끊는다.
     * 공고에서 만든 기록이면 관심·지원 완료 단계일 때 지우고, 그 뒤 단계면 거절한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param postingId (Long) 공고 ID
     * @exception com.seulgae.odyssey.global.error.ConflictException 서류 합격 이후 단계일 때
     */
    void unapply(Long memberId, Long postingId);
}
