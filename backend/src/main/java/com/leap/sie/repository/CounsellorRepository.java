package com.leap.sdi.repository;

import com.leap.sdi.entity.Counsellor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CounsellorRepository extends JpaRepository<Counsellor, String> {

    Optional<Counsellor> findByEmail(String email);
}
