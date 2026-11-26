package com.seulgae.odyssey.job.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.job.entity.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    Optional<JobApplication> findByIdAndMemberId(Long id, Long memberId);

    List<JobApplication> findByMemberIdOrderByUpdatedAtDesc(Long memberId);
}
