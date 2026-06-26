package com.leap.sdi.repository;

import com.leap.sdi.entity.StudentInsight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentInsightRepository extends JpaRepository<StudentInsight, String> {

    Optional<StudentInsight> findByStudentId(String studentId);
}
