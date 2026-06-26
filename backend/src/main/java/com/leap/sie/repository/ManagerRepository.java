package com.leap.sdi.repository;

import com.leap.sdi.entity.Manager;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ManagerRepository extends JpaRepository<Manager, String> {

    Optional<Manager> findByEmail(String email);
}
