package com.seulgae.odyssey.posting.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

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
 * 채용 공고 (공용). GPT 웹 검색 결과를 붙여넣어 등록하며, 모든 회원이 함께 본다.
 * 평점·직원 수·기업 형태는 GPT가 조사한 값이라 틀릴 수 있다. 등록 후에는 수정하지 않는다.
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see "tb_odsy_job_posting"
 */
@Entity
@Table(name = "tb_odsy_job_posting")
public class JobPosting extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "job_posting_id")
    private Long id;

    @Column(name = "registered_by", updatable = false)
    private Long registeredBy;

    @Column(name = "company_name", nullable = false, length = 100)
    private String companyName;

    @Column(name = "position_title", nullable = false, length = 200)
    private String positionTitle;

    @Column(name = "posting_url", nullable = false, length = 500)
    private String postingUrl;

    @Column(name = "url_key", nullable = false, length = 500, updatable = false)
    private String urlKey;

    @Column(name = "source", length = 50)
    private String source;

    @Column(name = "location", length = 100)
    private String location;

    @Column(name = "remote", nullable = false)
    private boolean remote;

    @Enumerated(EnumType.STRING)
    @Column(name = "career_level", nullable = false, length = 10)
    private CareerLevel careerLevel;

    @Column(name = "employment_type", length = 30)
    private String employmentType;

    @Column(name = "deadline_date")
    private LocalDate deadlineDate;

    @Column(name = "jobplanet_rating", precision = 2, scale = 1)
    private BigDecimal jobplanetRating;

    @Column(name = "employee_count")
    private Integer employeeCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "company_type", length = 10)
    private CompanyType companyType;

    @Column(name = "evidence_url", length = 500)
    private String evidenceUrl;

    @Column(name = "summary", length = 2000)
    private String summary;

    @Column(name = "tags", length = 500)
    private String tags;

    protected JobPosting() {
    }

    public JobPosting(Long registeredBy, String companyName, String positionTitle, String postingUrl, String urlKey,
                      String source, String location, boolean remote, CareerLevel careerLevel,
                      String employmentType, LocalDate deadlineDate, BigDecimal jobplanetRating,
                      Integer employeeCount, CompanyType companyType, String evidenceUrl, String summary,
                      List<String> tags) {
        this.registeredBy = registeredBy;
        this.companyName = companyName;
        this.positionTitle = positionTitle;
        this.postingUrl = postingUrl;
        this.urlKey = urlKey;
        this.source = source;
        this.location = location;
        this.remote = remote;
        this.careerLevel = careerLevel == null ? CareerLevel.ANY : careerLevel;
        this.employmentType = employmentType;
        this.deadlineDate = deadlineDate;
        this.jobplanetRating = jobplanetRating;
        this.employeeCount = employeeCount;
        this.companyType = companyType;
        this.evidenceUrl = evidenceUrl;
        this.summary = summary;
        this.tags = tags == null || tags.isEmpty() ? null : String.join(",", tags.stream()
                .filter(Objects::nonNull).map(t -> t.replace(',', ' ').strip()).filter(t -> !t.isEmpty()).toList());
    }

    /**
     * 등록한 회원인지 확인한다.
     *
     * @param memberId (Long) 확인할 회원 ID
     * @return 등록자면 true
     */
    public boolean isRegisteredBy(Long memberId) {
        return registeredBy != null && registeredBy.equals(memberId);
    }

    /**
     * 태그를 목록으로 돌려준다.
     *
     * @return 태그 목록 (없으면 빈 목록)
     */
    public List<String> tagList() {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(",")).map(String::strip).filter(t -> !t.isEmpty()).toList();
    }

    public Long getId() {
        return id;
    }

    public Long getRegisteredBy() {
        return registeredBy;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public String getPostingUrl() {
        return postingUrl;
    }

    public String getUrlKey() {
        return urlKey;
    }

    public String getSource() {
        return source;
    }

    public String getLocation() {
        return location;
    }

    public boolean isRemote() {
        return remote;
    }

    public CareerLevel getCareerLevel() {
        return careerLevel;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public LocalDate getDeadlineDate() {
        return deadlineDate;
    }

    public BigDecimal getJobplanetRating() {
        return jobplanetRating;
    }

    public Integer getEmployeeCount() {
        return employeeCount;
    }

    public CompanyType getCompanyType() {
        return companyType;
    }

    public String getEvidenceUrl() {
        return evidenceUrl;
    }

    public String getSummary() {
        return summary;
    }
}
