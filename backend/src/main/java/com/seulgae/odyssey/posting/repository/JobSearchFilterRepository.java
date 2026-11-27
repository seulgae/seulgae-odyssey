package com.seulgae.odyssey.posting.repository;

import com.seulgae.odyssey.posting.entity.JobSearchFilter;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 회원별 마지막 채용 공고 프롬프트 조건 (Spring Data JPA). ID = 회원 ID.
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.entity.JobSearchFilter
 */
public interface JobSearchFilterRepository extends JpaRepository<JobSearchFilter, Long> {
}
