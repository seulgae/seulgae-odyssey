package com.seulgae.odyssey.study.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.study.entity.Study;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyRepository extends JpaRepository<Study, Long> {

    Optional<Study> findByIdAndMemberId(Long id, Long memberId);

    List<Study> findByMemberIdOrderByUpdatedAtDesc(Long memberId);
}
