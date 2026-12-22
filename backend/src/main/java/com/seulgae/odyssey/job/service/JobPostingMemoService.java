package com.seulgae.odyssey.job.service;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 공개 채용 공고의 구조화 데이터와 본문을 읽어 메모 초안을 만든다. */
@Service
public class JobPostingMemoService {
    private static final Pattern JOBKOREA_PATH = Pattern.compile("(?i)/Recruit/GI_Read/([0-9]{1,12})/?");
    private static final Pattern SARAMIN_PATH = Pattern.compile("/(?:zf_user/jobs/(?:relay/)?view|job-search/view)/?");
    private static final Pattern RECRUIT_ID = Pattern.compile("(?:^|&)rec_idx=([0-9]{1,12})(?=&|$)");
    private static final Pattern POSITION_ID = Pattern.compile("(?:^|&)positionId=([A-Za-z0-9_-]{1,50})(?=&|$)");
    private static final Pattern JOBKOREA_TITLE = Pattern.compile("(.+?)\\s+채용\\s*-\\s*(.+?)\\s*\\|\\s*잡코리아");
    private static final Pattern DUTIES = Pattern.compile("주요\\s*업무|담당\\s*업무");
    private static final Set<String> JOBKOREA_HOSTS = Set.of("jobkorea.co.kr", "www.jobkorea.co.kr", "m.jobkorea.co.kr");
    private static final Set<String> SARAMIN_HOSTS = Set.of("saramin.co.kr", "www.saramin.co.kr", "m.saramin.co.kr");
    private static final String CANNOT_READ = "공개 공고 내용을 가져오지 못했어요. 주소를 확인하거나 메모를 직접 작성해 주세요.";
    private final JsonMapper mapper = JsonMapper.builder().build();

    /**
     * 잡코리아와 사람인의 공고 상세에서 확인된 문구로 메모를 구성한다.
     * @param postingUrl 공고 주소
     * @return 저장 전 확인할 메모 초안
     */
    public String readMemo(String postingUrl) {
        URI target = sourceUri(postingUrl);
        try {
            Document document = Jsoup.connect(target.toString())
                    .followRedirects(false)
                    .timeout(5000)
                    .maxBodySize(2_000_000)
                    .get();
            return extractMemo(target.getHost(), document);
        } catch (IOException error) {
            throw new IllegalArgumentException(CANNOT_READ);
        }
    }

    // 입력 주소에 바로 접속하지 않고 허용된 HTTPS 호스트의 공고 ID만 사용해 URL을 만든다.
    static URI sourceUri(String postingUrl) {
        URI input;
        try {
            input = URI.create(postingUrl.strip());
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("공고 주소 형식을 확인해 주세요.");
        }
        String host = input.getHost();
        if ("https".equalsIgnoreCase(input.getScheme()) && host != null
                && input.getPort() == -1 && input.getUserInfo() == null) {
            host = host.toLowerCase(Locale.ROOT);
            String query = input.getRawQuery() == null ? "" : input.getRawQuery();
            var jobkorea = JOBKOREA_PATH.matcher(input.getRawPath());
            if (JOBKOREA_HOSTS.contains(host) && jobkorea.matches()) {
                var position = POSITION_ID.matcher(query);
                String suffix = position.find() ? "?positionId=" + position.group(1) : "";
                return URI.create("https://www.jobkorea.co.kr/Recruit/GI_Read/" + jobkorea.group(1) + suffix);
            }
            var saramin = RECRUIT_ID.matcher(query);
            if (SARAMIN_HOSTS.contains(host) && SARAMIN_PATH.matcher(input.getRawPath()).matches() && saramin.find()) {
                return URI.create("https://www.saramin.co.kr/zf_user/jobs/view?rec_idx=" + saramin.group(1));
            }
        }
        throw new IllegalArgumentException("잡코리아 또는 사람인의 HTTPS 공고 상세 주소를 입력해 주세요.");
    }

    String extractMemo(String host, Document document) {
        if ("www.saramin.co.kr".equals(host)) {
            return saraminMemo(document);
        }
        return jobkoreaMemo(document);
    }

    private String saraminMemo(Document document) {
        String title = document.select("h1.tit_job").text();
        if (title.isBlank()) {
            throw new IllegalArgumentException(CANNOT_READ);
        }
        List<String> lines = new ArrayList<>();
        add(lines, "기업", document.select("[data-company-name]").attr("data-company-name"), 100);
        add(lines, "업종", detailValue(document.selectFirst(".jv_company"), "업종"), 120);
        add(lines, "공고", title, 200);
        Element summary = document.selectFirst(".jv_summary");
        for (String label : List.of("경력", "학력", "근무형태", "근무지역", "급여", "근무일시")) {
            add(lines, label, detailValue(summary, label).replace("지도보기", ""), 110);
        }
        add(lines, "마감", document.select(".jv_howto dt").stream().filter(element -> element.text().equals("마감일"))
                .findFirst().map(Element::nextElementSibling).map(Element::text).orElse(""), 80);
        add(lines, "공고 본문", details(document.selectFirst(".jv_detail")), 850);
        return limit(String.join("\n", lines), 1450);
    }

    private String jobkoreaMemo(Document document) {
        JsonNode posting = null;
        for (Element element : document.select("script[type=application/ld+json]")) {
            try {
                JsonNode candidate = mapper.readTree(element.data());
                if ("JobPosting".equals(candidate.path("@type").asString())) {
                    posting = candidate;
                    break;
                }
            } catch (JacksonException ignored) {
                // 채용 공고 외 구조화 데이터는 건너뛴다.
            }
        }
        List<String> lines = new ArrayList<>();
        String conditions = document.select("meta[property=og:description]").attr("content");
        if (posting != null && !posting.path("title").asString().isBlank()) {
            add(lines, "기업", posting.path("hiringOrganization").path("name").asString(), 100);
            add(lines, "공고", posting.path("title").asString(), 200);
            add(lines, "근무지", posting.path("jobLocation").path("address").path("streetAddress").asString(), 200);
            add(lines, "마감 표기", posting.path("validThrough").asString().replace('T', ' '), 80);
        } else {
            var headline = JOBKOREA_TITLE.matcher(document.select("meta[property=og:title]").attr("content"));
            if (!headline.matches() || !conditions.contains("경력")) {
                throw new IllegalArgumentException(CANNOT_READ);
            }
            add(lines, "기업", headline.group(1), 100);
            add(lines, "공고", headline.group(2), 200);
        }
        add(lines, "업종", document.select("div[id=corp-box-tooltip-container]:contains(산업(업종)) + div").text(), 120);
        add(lines, "조건", conditions, 240);
        String frame = document.select("iframe[srcdoc]").attr("srcdoc");
        add(lines, "공고 본문", details(Jsoup.parse(frame).body()), 850);
        return limit(String.join("\n", lines), 1450);
    }

    private static String detailValue(Element root, String name) {
        if (root == null) {
            return "";
        }
        for (Element term : root.select("dt")) {
            Element value = term.nextElementSibling();
            if (term.ownText().equals(name) && value != null && value.tagName().equals("dd")) {
                return value.text();
            }
        }
        return "";
    }

    private static String details(Element element) {
        if (element == null) {
            return "";
        }
        String text = element.text();
        var heading = DUTIES.matcher(text);
        return heading.find() ? text.substring(heading.start()) : text;
    }

    private static void add(List<String> lines, String label, String value, int maxLength) {
        if (!value.isBlank()) {
            lines.add(label + " — " + limit(value.strip(), maxLength));
        }
    }

    private static String limit(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        int end = maxLength - 1;
        if (Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end).stripTrailing() + "…";
    }
}
