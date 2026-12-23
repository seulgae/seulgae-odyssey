package com.seulgae.odyssey.job.entity;

import java.time.LocalDate;
import java.time.ZoneId;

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
 * 회원이 직접 등록한 회사 지원 내역.
 *
 * @author seulgae
 * @version 2.0, 개인 지원 현황
 * @see "tb_odsy_job_application"
 */
@Entity
@Table(name = "tb_odsy_job_application")
public class JobApplication extends BaseTimeEntity {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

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

    @Column(name = "resume_viewed_date")
    private LocalDate resumeViewedDate;

    @Column(name = "memo", length = 2000)
    private String memo;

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

    /** 지원 단계와 지원일을 건드리지 않고 확인된 공고 정보만 반영한다. */
    public void updatePostingDetails(String positionTitle, String channel, LocalDate deadlineDate, String memo) {
        if (positionTitle != null) this.positionTitle = positionTitle;
        if (channel != null) this.channel = channel;
        if (deadlineDate != null) this.deadlineDate = deadlineDate;
        if (memo != null) this.memo = memo;
    }

    /** 열람일을 기록하거나 열람 기록을 지운다. */
    public void updateResumeViewedDate(LocalDate date) {
        if (date != null && date.isAfter(LocalDate.now(SEOUL))) {
            throw new IllegalArgumentException("이력서 열람일은 오늘 또는 이전 날짜여야 해요.");
        }
        this.resumeViewedDate = date;
    }

    /**
     * 진행 단계를 바꾼다. 처음 '지원' 이후 단계로 바뀔 때 지원일이 비어 있으면 오늘로 채운다.
     *
     * @param status (JobApplicationStatus) 새 단계
     */
    public void changeStatus(JobApplicationStatus status) {
        this.status = status;
        if (appliedDate == null && status != JobApplicationStatus.INTERESTED) {
            this.appliedDate = LocalDate.now(SEOUL);
        }
    }

    public Long getId() {
        return id;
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

    public LocalDate getResumeViewedDate() {
        return resumeViewedDate;
    }

    public String getMemo() {
        return memo;
    }
}
