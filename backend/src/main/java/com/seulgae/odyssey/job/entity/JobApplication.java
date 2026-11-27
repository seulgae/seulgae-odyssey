package com.seulgae.odyssey.job.entity;

import java.time.LocalDate;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 회사 지원 현황 엔티티. 공용 채용 공고에서 등록한 행은 jobPostingId 로 그 공고와 연결된다.
 *
 * @author seulgae
 * @version 1.1, 채용 공고 연결(jobPostingId) 추가
 * @see "tb_odsy_job_application"
 */
@Entity
@Table(name = "tb_odsy_job_application")
public class JobApplication extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "job_application_id")
    private Long id;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "company_name", nullable = false, length = 100)
    private String companyName;

    @Column(name = "position_title", length = 200)
    private String positionTitle;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private JobApplicationStatus status;

    @Column(name = "channel", length = 50)
    private String channel;

    @Column(name = "posting_url", length = 500)
    private String postingUrl;

    @Column(name = "applied_date")
    private LocalDate appliedDate;

    @Column(name = "deadline_date")
    private LocalDate deadlineDate;

    @Column(name = "memo", length = 2000)
    private String memo;

    @Column(name = "job_posting_id")
    private Long jobPostingId;

    @Column(name = "created_from_posting", nullable = false)
    private boolean createdFromPosting;

    protected JobApplication() {
    }

    public JobApplication(Long memberId, String companyName, String positionTitle, JobApplicationStatus status,
                          String channel, String postingUrl, LocalDate appliedDate, LocalDate deadlineDate,
                          String memo) {
        this.memberId = memberId;
        update(companyName, positionTitle, status, channel, postingUrl, appliedDate, deadlineDate, memo);
    }

    /**
     * 내용을 수정한다. 단계가 없으면 INTERESTED(관심)로 둔다.
     *
     * @param companyName (String) 회사 이름
     * @param positionTitle (String) 포지션
     * @param status (JobApplicationStatus) 진행 단계
     * @param channel (String) 지원 경로
     * @param postingUrl (String) 공고 주소
     * @param appliedDate (LocalDate) 지원일
     * @param deadlineDate (LocalDate) 공고 마감일
     * @param memo (String) 메모
     */
    public void update(String companyName, String positionTitle, JobApplicationStatus status, String channel,
                       String postingUrl, LocalDate appliedDate, LocalDate deadlineDate, String memo) {
        this.companyName = companyName;
        this.positionTitle = positionTitle;
        this.channel = channel;
        this.postingUrl = postingUrl;
        this.appliedDate = appliedDate;
        this.deadlineDate = deadlineDate;
        this.memo = memo;
        changeStatus(status == null ? JobApplicationStatus.INTERESTED : status);
    }

    /**
     * 진행 단계를 바꾼다. 처음 '지원' 이후 단계로 바뀔 때 지원일이 비어 있으면 오늘로 채운다.
     *
     * @param status (JobApplicationStatus) 새 단계
     */
    public void changeStatus(JobApplicationStatus status) {
        this.status = status;
        if (appliedDate == null && status != JobApplicationStatus.INTERESTED) {
            this.appliedDate = LocalDate.now();
        }
    }

    /**
     * 공용 채용 공고와 연결한다. (공고에서 "지원 현황에 등록"할 때)
     *
     * @param jobPostingId (Long) 공고 ID
     */
    public void linkPosting(Long jobPostingId) {
        this.jobPostingId = jobPostingId;
    }

    /**
     * 공고에서 새로 만든 행으로 표시한다. (체크 해제 시 삭제 대상)
     */
    public void markCreatedFromPosting() {
        this.createdFromPosting = true;
    }

    /**
     * 공고와의 연결만 끊는다. (직접 넣어 둔 기록은 지우지 않는다)
     */
    public void unlinkPosting() {
        this.jobPostingId = null;
    }

    /**
     * 공고에서 등록한 뒤 아직 진행이 없는 단계(관심·지원 완료)인지 확인한다. 이 단계에서만 체크 해제로 지울 수 있다.
     *
     * @return 관심 또는 지원 완료면 true
     */
    public boolean isEarlyStage() {
        return status == JobApplicationStatus.INTERESTED || status == JobApplicationStatus.APPLIED;
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public JobApplicationStatus getStatus() {
        return status;
    }

    public String getChannel() {
        return channel;
    }

    public String getPostingUrl() {
        return postingUrl;
    }

    public LocalDate getAppliedDate() {
        return appliedDate;
    }

    public LocalDate getDeadlineDate() {
        return deadlineDate;
    }

    public String getMemo() {
        return memo;
    }

    public Long getJobPostingId() {
        return jobPostingId;
    }

    public boolean isCreatedFromPosting() {
        return createdFromPosting;
    }
}
