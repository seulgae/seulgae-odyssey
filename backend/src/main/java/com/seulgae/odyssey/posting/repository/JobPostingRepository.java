package com.seulgae.odyssey.posting.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.posting.dto.JobPostingDeadlineDTO;
import com.seulgae.odyssey.posting.entity.JobPosting;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/**
 * 채용 공고 조회·저장 (Spring Data JPA). 목록 검색은 Specification 으로 조건을 조립한다.
 *
 * @author seulgae
 * @version 1.0, 달력에 표시할 공고 마감일 조회
 * @see com.seulgae.odyssey.posting.entity.JobPosting
 */
public interface JobPostingRepository extends JpaRepository<JobPosting, Long>, JpaSpecificationExecutor<JobPosting> {

    /**
     * 정규화한 링크로 공고를 찾는다.
     *
     * @param urlKey (String) 정규화 링크
     * @return 공고 (없으면 empty)
     */
    Optional<JobPosting> findByUrlKey(String urlKey);

    /**
     * 정규화한 링크들 중 이미 있는 공고를 찾는다. (붙여넣기 중복 판단)
     *
     * @param urlKeys (Collection&lt;String&gt;) 정규화 링크 목록
     * @return 이미 있는 공고
     */
    List<JobPosting> findByUrlKeyIn(Collection<String> urlKeys);

    /**
     * 최근 등록한 공고 링크. (프롬프트의 "이미 있는 공고" 목록)
     *
     * @param pageable (Pageable) 개수 제한
     * @return 공고 원문 링크 (최신순)
     */
    @Query("select p.postingUrl from JobPosting p order by p.createdAt desc, p.id desc")
    List<String> findRecentUrls(Pageable pageable);

    /**
     * 요청 기간에 마감하는 공고를 달력용 요약으로 조회한다.
     *
     * @param start 조회 시작일
     * @param end 조회 종료일 (제외)
     * @return 마감일과 등록 순서로 정렬된 공고 요약
     */
    @Query("""
            select new com.seulgae.odyssey.posting.dto.JobPostingDeadlineDTO(p.id, p.companyName, p.positionTitle, p.deadlineDate)
            from JobPosting p
            where p.deadlineDate >= :start and p.deadlineDate < :end
            order by p.deadlineDate, p.id
            """)
    List<JobPostingDeadlineDTO> findDeadlines(LocalDate start, LocalDate end);
}
