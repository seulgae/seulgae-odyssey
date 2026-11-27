package com.seulgae.odyssey.posting;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.posting.service.impl.UrlKey;
import org.junit.jupiter.api.Test;

class UrlKeyTest {

    @Test
    void lowercasesHostDropsTrackingAndFragment() {
        assertThat(UrlKey.of("HTTPS://Www.Saramin.co.kr/zf_user/jobs/view?rec_idx=123&utm_source=x#top"))
                .contains("https://www.saramin.co.kr/zf_user/jobs/view?rec_idx=123");
    }

    @Test
    void trailingSlashIgnored() {
        assertThat(UrlKey.of("https://a.com/x/")).isEqualTo(UrlKey.of("https://a.com/x"));
        assertThat(UrlKey.of("https://a.com/")).contains("https://a.com");
    }

    @Test
    void queryParamsSorted() {
        assertThat(UrlKey.of("https://a.com/x?b=2&a=1")).contains("https://a.com/x?a=1&b=2");
    }

    @Test
    void defaultPortDropped() {
        assertThat(UrlKey.of("https://a.com:443/x")).contains("https://a.com/x");
        assertThat(UrlKey.of("http://a.com:80/x")).contains("http://a.com/x");
        assertThat(UrlKey.of("http://a.com:8080/x")).contains("http://a.com:8080/x");
    }

    @Test
    void trackingParamsDropped() {
        assertThat(UrlKey.of("https://a.com/x?fbclid=1&gclid=2&ref=gpt&utm_medium=m&id=7"))
                .contains("https://a.com/x?id=7");
    }

    @Test
    void invalidUrlsEmpty() {
        assertThat(UrlKey.of("ftp://a.com")).isEmpty();
        assertThat(UrlKey.of("javascript:alert(1)")).isEmpty();
        assertThat(UrlKey.of("")).isEmpty();
        assertThat(UrlKey.of(null)).isEmpty();
        assertThat(UrlKey.of("https://")).isEmpty();
        assertThat(UrlKey.of("not a url")).isEmpty();
    }
}
