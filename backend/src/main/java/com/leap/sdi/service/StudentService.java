package com.leap.sdi.service;

import com.leap.sdi.config.DemoClock;
import com.leap.sdi.dto.response.StudentDetailResponse;
import com.leap.sdi.entity.AiBriefData;
import com.leap.sdi.entity.Decision;
import org.springframework.stereotype.Service;

/**
 * Counsellor student detail (LLD §10). Produces the decision + AI Brief via their services (each
 * makes its Claude call outside any held DB tx), then delegates the read-tx assembly of the
 * detail response (profile, journey, computed-union timeline, signals, outcomes) to
 * {@link StudentReadTx}.
 */
@Service
public class StudentService {

    private final DecisionService decisionService;
    private final AiBriefService aiBriefService;
    private final StudentReadTx readTx;
    private final DemoClock clock;

    public StudentService(DecisionService decisionService, AiBriefService aiBriefService,
                          StudentReadTx readTx, DemoClock clock) {
        this.decisionService = decisionService;
        this.aiBriefService = aiBriefService;
        this.readTx = readTx;
        this.clock = clock;
    }

    /** Full detail, computing/loading the decision + AI Brief first (live Claude as needed). */
    public StudentDetailResponse detail(String studentId) {
        Decision decision = decisionService.getOrComputeDecision(studentId, clock.today());
        AiBriefData brief = aiBriefService.getOrPrepare(studentId, clock.today());
        return readTx.assemble(studentId, decision, brief);
    }
}
