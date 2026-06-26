package com.leap.sie.repository;

import com.leap.sie.entity.StudentInsight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentInsightRepository extends JpaRepository<StudentInsight, String> {

    Optional<StudentInsight> findByStudentId(String studentId);
}
