package com.leap.sie.service;

import com.leap.sie.common.ApiException;
import com.leap.sie.dto.request.OutcomeRequest;
import com.leap.sie.dto.response.OutcomeDto;
import com.leap.sie.entity.Decision;
import com.leap.sie.entity.Outcome;
import com.leap.sie.entity.Student;
import com.leap.sie.repository.DecisionRepository;
import com.leap.sie.repository.OutcomeRepository;
import com.leap.sie.repository.StudentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Write-tx boundary for {@link OutcomeService} (separate bean → proxied tx): saves the outcome and
 * applies the bounded learning-loop weight nudge, so the subsequent recompute Claude call happens
 * outside any held tx.
 */
@Component
public class OutcomeTx {

    private final StudentRepository students;
    private final DecisionRepository decisions;
    private final OutcomeRepository outcomes;
    private final LearningLoopService learningLoop;

    public OutcomeTx(StudentRepository students, DecisionRepository decisions,
                     OutcomeRepository outcomes, LearningLoopService learningLoop) {
        this.students = students;
        this.decisions = decisions;
        this.outcomes = outcomes;
        this.learningLoop = learningLoop;
    }

    @Transactional
    public OutcomeDto persistAndNudge(String studentId, OutcomeRequest req, LocalDate today) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));
        Decision latest = decisions.findByStudentIdAndForDate(studentId, today).orElse(null);

        Outcome outcome = new Outcome();
        outcome.setStudent(student);
        outcome.setCounsellor(student.getCounsellor());
        outcome.setDecision(latest);
        outcome.setType(req.type());
        outcome.setNote(req.note());
        outcome.setAt(Instant.now());
        outcomes.save(outcome);

        learningLoop.applyNudge(req.type(), latest);

        return new OutcomeDto(outcome.getId(), outcome.getType(), outcome.getNote(), outcome.getAt());
    }
}
