package com.leap.sie.repository;

import com.leap.sie.entity.Decision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DecisionRepository extends JpaRepository<Decision, String> {

    Optional<Decision> findByStudentIdAndForDate(String studentId, LocalDate forDate);

    /** Today's decisions for a counsellor's students (drives the brief queue). */
    List<Decision> findByForDateAndStudentCounsellorId(LocalDate forDate, String counsellorId);
}
