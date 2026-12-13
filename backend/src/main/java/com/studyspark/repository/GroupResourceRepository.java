package com.studyspark.repository;

import com.studyspark.entity.GroupResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroupResourceRepository extends JpaRepository<GroupResource, Long> {
    List<GroupResource> findByGroupIdOrderByCreatedAtDesc(Long groupId);
}
