package com.seulgae.odyssey.posting.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.posting.dto.ApplyRequestDTO;
import com.seulgae.odyssey.posting.dto.JobFilterDTO;
import com.seulgae.odyssey.posting.dto.JobPostingCardDTO;
import com.seulgae.odyssey.posting.dto.JobPostingDeadlineDTO;
import com.seulgae.odyssey.posting.dto.JobPostingImportResultDTO;
import com.seulgae.odyssey.posting.dto.JobPostingPageDTO;
import com.seulgae.odyssey.posting.dto.JobPostingPreviewDTO;
import com.seulgae.odyssey.posting.dto.PromptResultDTO;
import com.seulgae.odyssey.posting.dto.RawTextRequestDTO;
import com.seulgae.odyssey.posting.entity.CareerLevel;
import com.seulgae.odyssey.posting.entity.CompanyType;
import com.seulgae.odyssey.posting.service.JobPostingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 채용 공고(공용) API. 모두 로그인이 필요하다.
 *
 * @author seulgae
 * @version 1.0, 공고 목록을 페이지당 10건으로 조정
 * @see com.seulgae.odyssey.posting.service.JobPostingService
 */
@RestController
@RequestMapping("/api/v1/job-postings")
public class JobPostingController {

    private final JobPostingService postingService;

    public JobPostingController(JobPostingService postingService) {
        this.postingService = postingService;
    }

    /**
     * 공고 목록 (10건씩). 목록 조건은 프롬프트 조건과 같은 필터를 쓴다.
     *
     * @param me (LoginMember) 로그인 회원
     * @param q (String) 검색어
     * @param keywords (List&lt;String&gt;) 직무 키워드 (OR)
     * @param careerLevels (List&lt;CareerLevel&gt;) 경력 (OR, 무관 공고 포함)
     * @param minRating (BigDecimal) 최소 평점 (모르는 공고 포함)
     * @param minEmployees (Integer) 최소 직원 수 (모르는 공고 포함)
     * @param companyTypes (List&lt;CompanyType&gt;) 기업 형태 (OR)
     * @param regions (List&lt;String&gt;) 근무 지역 (OR)
     * @param remoteOk (Boolean) 재택 가능만
     * @param includeClosed (boolean) 마감 지난 공고 포함
     * @param sort (String) deadline / latest / rating
     * @param page (int) 페이지 (0부터)
     * @return 한 페이지
     */
    @GetMapping
    public JobPostingPageDTO list(@AuthenticationPrincipal LoginMember me,
                                  @RequestParam(required = false) String q,
                                  @RequestParam(required = false) List<String> keywords,
                                  @RequestParam(required = false) List<CareerLevel> careerLevels,
                                  @RequestParam(required = false) BigDecimal minRating,
                                  @RequestParam(required = false) Integer minEmployees,
                                  @RequestParam(required = false) List<CompanyType> companyTypes,
                                  @RequestParam(required = false) List<String> regions,
                                  @RequestParam(required = false) Boolean remoteOk,
                                  @RequestParam(defaultValue = "false") boolean includeClosed,
                                  @RequestParam(defaultValue = "deadline") String sort,
                                  @RequestParam(defaultValue = "0") int page) {
        JobFilterDTO filter = new JobFilterDTO(keywords, careerLevels, minRating, minEmployees, companyTypes,
                regions, remoteOk, null);
        return postingService.list(me.memberId(), filter, q, includeClosed, sort, page);
    }

    /**
     * 지정한 달의 공용 채용 공고 마감 요약을 조회한다.
     *
     * @param monthStart 표시할 달의 기준일 (YYYY-MM-DD)
     * @return 달력에 표시할 공고 요약
     */
    @GetMapping("/deadlines")
    public List<JobPostingDeadlineDTO> deadlines(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate monthStart) {
        return postingService.deadlines(monthStart);
    }

    /**
     * 내가 마지막으로 쓴 프롬프트 조건.
     *
     * @param me (LoginMember) 로그인 회원
     * @return 조건 (없으면 빈 조건)
     */
    @GetMapping("/filter")
    public JobFilterDTO filter(@AuthenticationPrincipal LoginMember me) {
        return postingService.loadFilter(me.memberId());
    }

    /**
     * 조건으로 GPT 프롬프트를 만든다. (조건은 저장된다)
     *
     * @param me (LoginMember) 로그인 회원
     * @param filter (JobFilterDTO) 검색 조건
     * @return 프롬프트
     */
    @PostMapping("/prompt")
    public PromptResultDTO prompt(@AuthenticationPrincipal LoginMember me, @Valid @RequestBody JobFilterDTO filter) {
        return postingService.prompt(me.memberId(), filter);
    }

    /**
     * GPT 결과 미리보기 (저장하지 않음).
     *
     * @param request (RawTextRequestDTO) GPT 답변 원문
     * @return 신규·중복·오류
     */
    @PostMapping("/preview")
    public JobPostingPreviewDTO preview(@Valid @RequestBody RawTextRequestDTO request) {
        return postingService.preview(request.rawText());
    }

    /**
     * GPT 결과 중 신규 공고 등록.
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (RawTextRequestDTO) GPT 답변 원문
     * @return 등록 결과
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobPostingImportResultDTO importPostings(@AuthenticationPrincipal LoginMember me,
                                                    @Valid @RequestBody RawTextRequestDTO request) {
        return postingService.importPostings(me.memberId(), request.rawText());
    }

    /**
     * 공고 삭제 (등록자만).
     *
     * @param me (LoginMember) 로그인 회원
     * @param postingId (Long) 공고 ID
     */
    @DeleteMapping("/{postingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LoginMember me, @PathVariable Long postingId) {
        postingService.delete(me.memberId(), postingId);
    }

    /**
     * 공고를 내 회사 지원 현황에 등록 (체크).
     *
     * @param me (LoginMember) 로그인 회원
     * @param postingId (Long) 공고 ID
     * @param request (ApplyRequestDTO) 관심 / 지원 완료
     * @return 등록 후 카드
     */
    @PostMapping("/{postingId}/application")
    public JobPostingCardDTO apply(@AuthenticationPrincipal LoginMember me, @PathVariable Long postingId,
                                   @Valid @RequestBody ApplyRequestDTO request) {
        return postingService.apply(me.memberId(), postingId, request.status());
    }

    /**
     * 체크 해제 (관심·지원 완료 단계면 지원 현황 삭제).
     *
     * @param me (LoginMember) 로그인 회원
     * @param postingId (Long) 공고 ID
     */
    @DeleteMapping("/{postingId}/application")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unapply(@AuthenticationPrincipal LoginMember me, @PathVariable Long postingId) {
        postingService.unapply(me.memberId(), postingId);
    }
}
