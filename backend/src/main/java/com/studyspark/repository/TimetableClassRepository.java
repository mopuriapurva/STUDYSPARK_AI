package com.studyspark.repository;

import com.studyspark.entity.TimetableClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TimetableClassRepository extends JpaRepository<TimetableClass, Long> {
    List<TimetableClass> findByUserIdOrderByDayOfWeekAscStartTimeAsc(Long userId);
    List<TimetableClass> findByUserIdAndDayOfWeekOrderByStartTimeAsc(Long userId, Integer dayOfWeek);
    Optional<TimetableClass> findByIdAndUserId(Long id, Long userId);
}
