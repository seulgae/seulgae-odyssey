package com.seulgae.odyssey.posting.service.impl;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 채용 공고 링크를 중복 판단용 키로 정규화한다.
 * 스킴·호스트 소문자, 기본 포트·fragment·추적 파라미터 제거, 파라미터 이름순 정렬, 끝 "/" 제거.
 * 예) {@code HTTPS://A.com/x/?utm_source=gpt#top} → {@code https://a.com/x}
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.entity.JobPosting
 */
public final class UrlKey {

    private static final Set<String> TRACKING = Set.of("fbclid", "gclid", "ref", "igshid", "mc_eid");

    private UrlKey() {
    }

    /**
     * 링크를 정규화한다.
     *
     * @param url (String) 원래 링크
     * @return 정규화한 키 (http(s) 주소가 아니거나 해석할 수 없으면 empty)
     */
    public static Optional<String> of(String url) {
        if (url == null || url.isBlank()) {
            return Optional.empty();
        }
        URI uri;
        try {
            uri = new URI(url.strip());
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost();
        if (!scheme.equals("http") && !scheme.equals("https") || host == null || host.isBlank()) {
            return Optional.empty();
        }
        int port = uri.getPort();
        boolean defaultPort = port == -1 || scheme.equals("http") && port == 80 || scheme.equals("https") && port == 443;

        StringBuilder key = new StringBuilder(scheme).append("://").append(host.toLowerCase(Locale.ROOT));
        if (!defaultPort) {
            key.append(':').append(port);
        }
        String path = uri.getRawPath() == null ? "" : uri.getRawPath();
        while (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        key.append(path);

        String query = uri.getRawQuery();
        if (query != null && !query.isBlank()) {
            String kept = Arrays.stream(query.split("&"))
                    .filter(pair -> !pair.isBlank())
                    .filter(pair -> {
                        String name = pair.split("=", 2)[0].toLowerCase(Locale.ROOT);
                        return !name.startsWith("utm_") && !TRACKING.contains(name);
                    })
                    .sorted()
                    .collect(Collectors.joining("&"));
            if (!kept.isEmpty()) {
                key.append('?').append(kept);
            }
        }
        return Optional.of(key.toString());
    }
}
