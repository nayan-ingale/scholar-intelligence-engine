package com.leap.sdi.repository;

import com.leap.sdi.entity.LlmInteraction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LlmInteractionRepository extends JpaRepository<LlmInteraction, String> {
}
