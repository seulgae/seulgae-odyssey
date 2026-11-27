package com.seulgae.odyssey.posting.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.job.entity.JobApplication;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.posting.entity.CareerLevel;
import com.seulgae.odyssey.posting.entity.CompanyType;
import com.seulgae.odyssey.posting.entity.JobPosting;

/**
 * 채용 공고 카드. 내 지원 현황과 연결돼 있으면 applicationId·applicationStatus 가 채워진다(체크 표시).
 *
 * @param id (Long) 공고 ID
 * @param companyName (String) 회사 이름
 * @param positionTitle (String) 포지션
 * @param postingUrl (String) 공고 원문 링크
 * @param source (String) 공고가 올라온 곳
 * @param location (String) 근무지
 * @param remote (boolean) 재택 가능
 * @param careerLevel (CareerLevel) 경력
 * @param employmentType (String) 고용 형태
 * @param deadlineDate (LocalDate) 마감일 (상시면 null)
 * @param jobplanetRating (BigDecimal) 잡플래닛 평점 (GPT 조사)
 * @param employeeCount (Integer) 직원 수 (GPT 조사)
 * @param companyType (CompanyType) 기업 형태
 * @param evidenceUrl (String) 평점·규모 출처
 * @param summary (String) 요약
 * @param tags (List&lt;String&gt;) 태그
 * @param mine (boolean) 내가 등록한 공고인지
 * @param applicationId (Long) 연결된 내 지원 현황 ID (없으면 null)
 * @param applicationStatus (JobApplicationStatus) 연결된 내 지원 현황 상태
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.dto.JobPostingPageDTO
 */
public record JobPostingCardDTO(Long id, String companyName, String positionTitle, String postingUrl, String source,
                                String location, boolean remote, CareerLevel careerLevel, String employmentType,
                                LocalDate deadlineDate, BigDecimal jobplanetRating, Integer employeeCount,
                                CompanyType companyType, String evidenceUrl, String summary, List<String> tags,
                                boolean mine, Long applicationId, JobApplicationStatus applicationStatus) {

    /**
     * 공고와 내 연결 지원 현황으로 카드를 만든다.
     *
     * @param p (JobPosting) 공고
     * @param memberId (Long) 로그인 회원 ID
     * @param application (JobApplication) 연결된 내 지원 현황 (없으면 null)
     * @return 카드
     */
    public static JobPostingCardDTO of(JobPosting p, Long memberId, JobApplication application) {
        return new JobPostingCardDTO(p.getId(), p.getCompanyName(), p.getPositionTitle(), p.getPostingUrl(),
                p.getSource(), p.getLocation(), p.isRemote(), p.getCareerLevel(), p.getEmploymentType(),
                p.getDeadlineDate(), p.getJobplanetRating(), p.getEmployeeCount(), p.getCompanyType(),
                p.getEvidenceUrl(), p.getSummary(), p.tagList(), p.isRegisteredBy(memberId),
                application == null ? null : application.getId(),
                application == null ? null : application.getStatus());
    }
}
