package com.seulgae.odyssey.posting.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.seulgae.odyssey.global.error.ConflictException;
import com.seulgae.odyssey.global.error.ForbiddenException;
import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.job.entity.JobApplication;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.job.repository.JobApplicationRepository;
import com.seulgae.odyssey.posting.dto.JobFilterDTO;
import com.seulgae.odyssey.posting.dto.JobPostingCardDTO;
import com.seulgae.odyssey.posting.dto.JobPostingDeadlineDTO;
import com.seulgae.odyssey.posting.dto.JobPostingImportItemDTO;
import com.seulgae.odyssey.posting.dto.JobPostingImportResultDTO;
import com.seulgae.odyssey.posting.dto.JobPostingPageDTO;
import com.seulgae.odyssey.posting.dto.JobPostingParseResultDTO;
import com.seulgae.odyssey.posting.dto.JobPostingPreviewDTO;
import com.seulgae.odyssey.posting.dto.JobPostingPreviewRowDTO;
import com.seulgae.odyssey.posting.dto.PromptResultDTO;
import com.seulgae.odyssey.posting.entity.JobPosting;
import com.seulgae.odyssey.posting.entity.JobSearchFilter;
import com.seulgae.odyssey.posting.repository.JobPostingRepository;
import com.seulgae.odyssey.posting.repository.JobPostingSpecs;
import com.seulgae.odyssey.posting.repository.JobSearchFilterRepository;
import com.seulgae.odyssey.posting.service.JobPostingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * 채용 공고 서비스 구현.
 * 공고는 공용, 체크(지원 현황 등록)는 회원별이며 연결은 지원 현황의 job_posting_id 하나로만 관리한다.
 *
 * @author seulgae
 * @version 1.0, 공고 목록 페이징 범위 보정
 * @see com.seulgae.odyssey.posting.service.JobPostingService
 */
@Service
@Transactional(readOnly = true)
public class JobPostingServiceImpl implements JobPostingService {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final String NEW = "NEW";
    private static final String DUPLICATE = "DUPLICATE";

    private final JobPostingRepository postingRepository;
    private final JobSearchFilterRepository filterRepository;
    private final JobApplicationRepository applicationRepository;
    private final JobPostingPromptBuilder promptBuilder;
    private final JobPostingImportParser parser;
    private final JsonMapper json = JsonMapper.builder().build();

    public JobPostingServiceImpl(JobPostingRepository postingRepository, JobSearchFilterRepository filterRepository,
                                 JobApplicationRepository applicationRepository,
                                 JobPostingPromptBuilder promptBuilder, JobPostingImportParser parser) {
        this.postingRepository = postingRepository;
        this.filterRepository = filterRepository;
        this.applicationRepository = applicationRepository;
        this.promptBuilder = promptBuilder;
        this.parser = parser;
    }

    @Override
    public JobFilterDTO loadFilter(Long memberId) {
        return filterRepository.findById(memberId)
                .map(saved -> readFilter(saved.getFilterJson()))
                .orElseGet(JobFilterDTO::empty);
    }

    @Override
    @Transactional
    public PromptResultDTO prompt(Long memberId, JobFilterDTO filter) {
        JobFilterDTO normalized = (filter == null ? JobFilterDTO.empty() : filter).normalized();
        String filterJson = json.writeValueAsString(normalized);
        filterRepository.findById(memberId).ifPresentOrElse(saved -> saved.change(filterJson),
                () -> filterRepository.save(new JobSearchFilter(memberId, filterJson)));
        List<String> exclude = postingRepository.findRecentUrls(PageRequest.of(0, EXCLUDE_LIMIT));
        return new PromptResultDTO(promptBuilder.build(normalized, today(), exclude));
    }

    @Override
    public JobPostingPreviewDTO preview(String rawText) {
        Plan plan = plan(rawText);
        return new JobPostingPreviewDTO(plan.rows, plan.parsed.errors(), plan.newItems.size(), plan.duplicates);
    }

    @Override
    @Transactional
    public JobPostingImportResultDTO importPostings(Long memberId, String rawText) {
        Plan plan = plan(rawText);
        if (plan.newItems.isEmpty() && !plan.parsed.errors().isEmpty()) {
            throw new InvalidRequestException("등록할 수 있는 공고가 없습니다.", plan.parsed.errors());
        }
        for (JobPostingImportItemDTO item : plan.newItems) {
            postingRepository.save(new JobPosting(memberId, item.companyName(), item.positionTitle(),
                    item.postingUrl(), item.urlKey(), item.source(), item.location(), item.remote(),
                    item.careerLevel(), item.employmentType(), item.deadlineDate(), item.jobplanetRating(),
                    item.employeeCount(), item.companyType(), item.evidenceUrl(), item.summary(), item.tags()));
        }
        return new JobPostingImportResultDTO(plan.newItems.size(), plan.duplicates, plan.parsed.errors().size());
    }

    /** {@inheritDoc} */
    @Override
    public JobPostingPageDTO list(Long memberId, JobFilterDTO filter, String q, boolean includeClosed, String sort,
                                  int page) {
        JobFilterDTO normalized = (filter == null ? JobFilterDTO.empty() : filter).normalized();
        var specification = JobPostingSpecs.matching(normalized, q, includeClosed, today());
        PageRequest request = PageRequest.of(Math.max(0, page), PAGE_SIZE, sortOf(sort));
        Page<JobPosting> result = postingRepository.findAll(specification, request);
        if (result.getTotalPages() > 0 && result.getNumber() >= result.getTotalPages()) {
            result = postingRepository.findAll(specification, request.withPage(result.getTotalPages() - 1));
        }
        Map<Long, JobApplication> mine = applicationRepository.findByMemberIdAndJobPostingIdIn(memberId,
                        result.getContent().stream().map(JobPosting::getId).toList()).stream()
                .collect(Collectors.toMap(JobApplication::getJobPostingId, Function.identity()));
        List<JobPostingCardDTO> items = result.getContent().stream()
                .map(p -> JobPostingCardDTO.of(p, memberId, mine.get(p.getId())))
                .toList();
        return new JobPostingPageDTO(items, result.getNumber(), result.getTotalPages(), result.getTotalElements());
    }

    /** {@inheritDoc} */
    @Override
    public List<JobPostingDeadlineDTO> deadlines(LocalDate monthStart) {
        LocalDate firstDay = monthStart.withDayOfMonth(1);
        return postingRepository.findDeadlines(firstDay, firstDay.plusMonths(1));
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long postingId) {
        JobPosting posting = get(postingId);
        if (!posting.isRegisteredBy(memberId)) {
            throw new ForbiddenException("등록한 사람만 삭제할 수 있습니다.");
        }
        // 지원 기록은 남기고 연결만 끊는다 (DB 의 ON DELETE SET NULL 과 같지만, 영속성 컨텍스트도 맞춘다)
        applicationRepository.unlinkPosting(postingId);
        postingRepository.deleteById(postingId);
    }

    @Override
    @Transactional
    public JobPostingCardDTO apply(Long memberId, Long postingId, JobApplicationStatus status) {
        if (status != JobApplicationStatus.INTERESTED && status != JobApplicationStatus.APPLIED) {
            throw new IllegalArgumentException("관심 또는 지원 완료로만 등록할 수 있습니다.");
        }
        JobPosting posting = get(postingId);
        if (applicationRepository.findByMemberIdAndJobPostingId(memberId, postingId).isPresent()) {
            throw new ConflictException("이미 회사 지원 현황에 등록한 공고입니다.");
        }
        // 같은 링크로 직접 넣어 둔 기록이 있으면 새로 만들지 않고 연결한다
        JobApplication application = applicationRepository.findByMemberIdAndJobPostingIdIsNull(memberId).stream()
                .filter(job -> job.getPostingUrl() != null
                        && UrlKey.of(job.getPostingUrl()).map(posting.getUrlKey()::equals).orElse(false))
                .findFirst()
                .orElse(null);
        if (application != null) {
            // 직접 넣어 둔 기록: 진행 단계는 그대로 두고, 관심 → 지원 완료로 올리는 것만 반영한다
            if (application.getStatus() == JobApplicationStatus.INTERESTED
                    && status == JobApplicationStatus.APPLIED) {
                application.changeStatus(status);
            }
        } else {
            application = applicationRepository.save(new JobApplication(memberId, posting.getCompanyName(),
                    posting.getPositionTitle(), status, posting.getSource(), posting.getPostingUrl(),
                    status == JobApplicationStatus.APPLIED ? today() : null, posting.getDeadlineDate(), null));
            application.markCreatedFromPosting();
        }
        application.linkPosting(postingId);
        return JobPostingCardDTO.of(posting, memberId, application);
    }

    @Override
    @Transactional
    public void unapply(Long memberId, Long postingId) {
        JobApplication application = applicationRepository.findByMemberIdAndJobPostingId(memberId, postingId)
                .orElseThrow(() -> new NotFoundException("회사 지원 현황에 등록하지 않은 공고입니다."));
        if (!application.isCreatedFromPosting()) {
            // 직접 넣어 둔 기록은 지우지 않고 공고와의 연결만 끊는다
            application.unlinkPosting();
            return;
        }
        if (!application.isEarlyStage()) {
            throw new ConflictException("진행 중인 지원은 회사 지원 현황에서 정리해 주세요.");
        }
        applicationRepository.delete(application);
    }

    private JobPosting get(Long postingId) {
        return postingRepository.findById(postingId)
                .orElseThrow(() -> new NotFoundException("채용 공고를 찾을 수 없습니다."));
    }

    // 읽은 공고를 신규/중복으로 나눈다. 이미 있는 링크, 또는 같은 붙여넣기 안에서 앞에 나온 링크는 중복이다.
    private Plan plan(String rawText) {
        JobPostingParseResultDTO parsed = parser.parse(rawText);
        Set<String> existing = postingRepository.findByUrlKeyIn(
                        parsed.items().stream().map(JobPostingImportItemDTO::urlKey).toList()).stream()
                .map(JobPosting::getUrlKey)
                .collect(Collectors.toSet());
        Set<String> seen = new HashSet<>(existing);
        List<JobPostingPreviewRowDTO> rows = new ArrayList<>();
        List<JobPostingImportItemDTO> newItems = new ArrayList<>();
        int duplicates = 0;
        for (JobPostingImportItemDTO item : parsed.items()) {
            boolean isNew = seen.add(item.urlKey());
            if (isNew) {
                newItems.add(item);
            } else {
                duplicates++;
            }
            rows.add(new JobPostingPreviewRowDTO(item.index(), isNew ? NEW : DUPLICATE, item.companyName(),
                    item.positionTitle(), item.postingUrl(), item.deadlineDate()));
        }
        return new Plan(parsed, rows, newItems, duplicates);
    }

    private JobFilterDTO readFilter(String filterJson) {
        try {
            return json.readValue(filterJson, JobFilterDTO.class).normalized();
        } catch (JacksonException e) {
            return JobFilterDTO.empty();
        }
    }

    private static Sort sortOf(String sort) {
        if (sort == null || sort.isBlank() || "deadline".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Order.asc("deadlineDate").nullsLast(), Sort.Order.desc("id"));
        }
        if ("latest".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        }
        if ("rating".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Order.desc("jobplanetRating").nullsLast(), Sort.Order.desc("id"));
        }
        throw new IllegalArgumentException("sort는 deadline, latest, rating 중 하나여야 합니다.");
    }

    private static LocalDate today() {
        return LocalDate.now(KOREA);
    }

    private record Plan(JobPostingParseResultDTO parsed, List<JobPostingPreviewRowDTO> rows,
                        List<JobPostingImportItemDTO> newItems, int duplicates) {
    }
}
