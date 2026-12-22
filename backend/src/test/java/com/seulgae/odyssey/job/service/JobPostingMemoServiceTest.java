package com.seulgae.odyssey.job.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

/** 공고 URL 변환과 공급처별 메모 추출을 확인한다. */
class JobPostingMemoServiceTest {
    private final JobPostingMemoService service = new JobPostingMemoService();

    @Test
    void normalizesSupportedProviderUrls() {
        assertThat(JobPostingMemoService.sourceUri(
                "https://m.jobkorea.co.kr/Recruit/GI_Read/50549734?Oem_Code=C1&positionId=Job42").toString())
                .isEqualTo("https://www.jobkorea.co.kr/Recruit/GI_Read/50549734?positionId=Job42");
        assertThat(JobPostingMemoService.sourceUri(
                "https://m.saramin.co.kr/job-search/view?rec_idx=55718258&referNonce=example").toString())
                .isEqualTo("https://www.saramin.co.kr/zf_user/jobs/view?rec_idx=55718258");
        assertThatThrownBy(() -> JobPostingMemoService.sourceUri("https://www.jobkorea.co.kr/Company/1875009/Info"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> JobPostingMemoService.sourceUri("https://example.com/Recruit/GI_Read/50549734"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void readsJobkoreaMetadataAndPostingText() {
        var document = Jsoup.parse("""
                <meta property="og:description" content="경력 2년 이상, 정규직">
                <script type="application/ld+json">
                {"@type":"JobPosting","title":"Java 개발자","hiringOrganization":{"name":"오디세이"},
                 "jobLocation":{"address":{"streetAddress":"서울 마포구"}},"validThrough":"2027-01-15T23:59"}
                </script>
                <div id="corp-box-tooltip-container">산업(업종)</div><div>솔루션·SI</div>
                <iframe srcdoc="&lt;p&gt;담당 업무&lt;/p&gt;&lt;p&gt;시스템 운영&lt;/p&gt;"></iframe>
                """);
        assertThat(service.extractMemo("www.jobkorea.co.kr", document))
                .contains("기업 — 오디세이", "공고 — Java 개발자", "업종 — 솔루션·SI",
                        "근무지 — 서울 마포구", "2027-01-15 23:59", "담당 업무 시스템 운영");
    }

    @Test
    void readsOldJobkoreaPostingWithoutStructuredData() {
        var document = Jsoup.parse("""
                <meta property="og:title" content="오디세이 채용 - Java 개발자 | 잡코리아">
                <meta property="og:description" content="경력 : 경력무관, 마감일 : 2026.11.27">
                """);
        assertThat(service.extractMemo("www.jobkorea.co.kr", document))
                .contains("기업 — 오디세이", "공고 — Java 개발자", "2026.11.27");
    }

    @Test
    void readsSaraminDetailsAndRejectsUnavailablePages() {
        var document = Jsoup.parse("""
                <h1 class="tit_job">웹 개발자</h1>
                <div data-company-name="오디세이"></div>
                <dl class="jv_company"><dt>업종</dt><dd>소프트웨어 개발</dd></dl>
                <dl class="jv_summary"><dt>근무형태</dt><dd>정규직</dd></dl>
                <dl class="jv_howto"><dt>마감일</dt><dd>2026.12.31 23:59</dd></dl>
                <div class="jv_detail"><p>주요업무</p><p>대학 성과관리 시스템 개발</p></div>
                """);
        assertThat(service.extractMemo("www.saramin.co.kr", document))
                .contains("기업 — 오디세이", "업종 — 소프트웨어 개발", "공고 — 웹 개발자",
                        "정규직", "2026.12.31 23:59", "대학 성과관리 시스템 개발");
        assertThatThrownBy(() -> service.extractMemo("www.saramin.co.kr", Jsoup.parse("<h1>로그인</h1>")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
