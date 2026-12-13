package com.studyspark.repository;

import com.studyspark.entity.StudyGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudyGroupRepository extends JpaRepository<StudyGroup, Long> {
    Optional<StudyGroup> findByInviteCode(String inviteCode);
    List<StudyGroup> findByIsPublicOrderByCreatedAtDesc(Integer isPublic);
}
