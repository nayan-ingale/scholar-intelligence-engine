package com.leap.sie.repository;

import com.leap.sie.entity.Counsellor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CounsellorRepository extends JpaRepository<Counsellor, String> {

    Optional<Counsellor> findByEmail(String email);
}
