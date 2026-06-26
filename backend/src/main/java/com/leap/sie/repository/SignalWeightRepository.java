package com.leap.sdi.repository;

import com.leap.sdi.entity.SignalWeight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SignalWeightRepository extends JpaRepository<SignalWeight, String> {

    Optional<SignalWeight> findBySignal(String signal);
}
