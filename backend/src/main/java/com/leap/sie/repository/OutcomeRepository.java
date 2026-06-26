package com.leap.sdi.repository;

import com.leap.sdi.entity.Outcome;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutcomeRepository extends JpaRepository<Outcome, String> {

    List<Outcome> findByStudentIdOrderByAtDesc(String studentId);
}
