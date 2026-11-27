package com.seulgae.odyssey.posting.repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.seulgae.odyssey.posting.dto.JobFilterDTO;
import com.seulgae.odyssey.posting.entity.CareerLevel;
import com.seulgae.odyssey.posting.entity.JobPosting;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

/**
 * 채용 공고 목록 조건. 프롬프트와 같은 필터({@link JobFilterDTO})를 SQL 조건으로 바꾼다.
 * 경력 무관(ANY) 공고와 평점·직원 수를 모르는(null) 공고는 해당 조건에 걸리지 않고 포함된다.
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.repository.JobPostingRepository
 */
public final class JobPostingSpecs {

    private JobPostingSpecs() {
    }

    /**
     * 목록 조건을 만든다.
     *
     * @param filter (JobFilterDTO) 정리된 필터
     * @param q (String) 검색어 (회사·포지션·요약·태그, 없으면 null)
     * @param includeClosed (boolean) 마감 지난 공고도 볼지
     * @param today (LocalDate) 기준일 (한국 시간)
     * @return 조건
     */
    public static Specification<JobPosting> matching(JobFilterDTO filter, String q, boolean includeClosed,
                                                     LocalDate today) {
        return (root, query, cb) -> {
            List<Predicate> and = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                and.add(textMatches(root, cb, List.of(q.strip())));
            }
            if (!filter.keywords().isEmpty()) {
                and.add(textMatches(root, cb, filter.keywords()));
            }
            if (!filter.careerLevels().isEmpty()) {
                List<CareerLevel> levels = new ArrayList<>(filter.careerLevels());
                levels.add(CareerLevel.ANY);
                and.add(root.get("careerLevel").in(levels));
            }
            if (!filter.companyTypes().isEmpty()) {
                and.add(root.get("companyType").in(filter.companyTypes()));
            }
            if (filter.minRating() != null) {
                and.add(cb.or(cb.isNull(root.get("jobplanetRating")),
                        cb.greaterThanOrEqualTo(root.get("jobplanetRating"), filter.minRating())));
            }
            if (filter.minEmployees() != null && filter.minEmployees() > 0) {
                and.add(cb.or(cb.isNull(root.get("employeeCount")),
                        cb.greaterThanOrEqualTo(root.get("employeeCount"), filter.minEmployees())));
            }
            if (!filter.regions().isEmpty()) {
                Expression<String> location = cb.lower(cb.coalesce(root.get("location"), ""));
                and.add(cb.or(filter.regions().stream()
                        .map(region -> cb.like(location, pattern(region), '\\'))
                        .toArray(Predicate[]::new)));
            }
            if (Boolean.TRUE.equals(filter.remoteOk())) {
                and.add(cb.isTrue(root.get("remote")));
            }
            if (!includeClosed) {
                and.add(cb.or(cb.isNull(root.get("deadlineDate")),
                        cb.greaterThanOrEqualTo(root.get("deadlineDate"), today)));
            }
            return cb.and(and.toArray(Predicate[]::new));
        };
    }

    // 여러 단어 중 하나라도 회사·포지션·요약·태그에 들어 있으면 (OR)
    private static Predicate textMatches(Root<JobPosting> root, CriteriaBuilder cb, List<String> words) {
        List<Predicate> or = new ArrayList<>();
        for (String word : words) {
            String like = pattern(word);
            for (String field : List.of("companyName", "positionTitle", "summary", "tags")) {
                or.add(cb.like(cb.lower(cb.coalesce(root.get(field), "")), like, '\\'));
            }
        }
        return cb.or(or.toArray(Predicate[]::new));
    }

    // 소문자 LIKE 패턴. % _ \ 는 글자 그대로 찾도록 이스케이프한다.
    private static String pattern(String word) {
        return "%" + word.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
