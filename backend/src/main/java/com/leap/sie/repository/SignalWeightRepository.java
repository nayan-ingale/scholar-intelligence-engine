package com.leap.sie.repository;

import com.leap.sie.entity.SignalWeight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SignalWeightRepository extends JpaRepository<SignalWeight, String> {

    Optional<SignalWeight> findBySignal(String signal);
}
