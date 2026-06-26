package com.leap.sdi.seed;

import com.leap.sdi.common.enums.Role;
import com.leap.sdi.config.DemoClock;
import com.leap.sdi.entity.ChatConversation;
import com.leap.sdi.entity.Counsellor;
import com.leap.sdi.entity.Course;
import com.leap.sdi.entity.Manager;
import com.leap.sdi.entity.SignalWeight;
import com.leap.sdi.entity.Student;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;
import com.leap.sdi.llm.AiGateway;
import com.leap.sdi.repository.ChatConversationRepository;
import com.leap.sdi.repository.CounsellorRepository;
import com.leap.sdi.repository.CourseRepository;
import com.leap.sdi.repository.ManagerRepository;
import com.leap.sdi.repository.SignalWeightRepository;
import com.leap.sdi.repository.StudentRepository;
import com.leap.sdi.repository.UniversityRepository;
import com.leap.sdi.service.SignalWeightProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.task.TaskExecutor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Seeds the whole demo world on boot (LLD §20) — only when the DB is empty. Deterministic: a fixed
 * RNG seed + {@code DemoClock.today}. Creates the catalog (~20 universities / ~40 courses), people
 * (1 Manager, 3 Counsellors incl. 1 FINANCE_COUNSELLOR, each with a seeded login), the 15 archetype
 * students with journeys + transcripts + insights, and the default signal weights.
 *
 * <p><b>Pre-warm (LLD §20.5):</b> if the AI Gateway is configured, run REAL AI per
 * student (parallelised on {@code prewarmExecutor}): conversation-signal extraction → StudentInsight,
 * {@code decisionReasoning} → Decision, {@code aiBriefPreparation} → AI Brief. If NOT configured,
 * the pre-warm is SKIPPED with a clear WARNING — the full world is still created and decisions/AI
 * briefs compute live on first view once it is set. Reasoning is never fabricated. Honors
 * {@code SDI_SEED_MODE=lite}.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final long RNG_SEED = 20260626L;

    private final ManagerRepository managers;
    private final CounsellorRepository counsellors;
    private final UniversityRepository universities;
    private final CourseRepository courses;
    private final StudentRepository students;
    private final ChatConversationRepository conversations;
    private final SignalWeightRepository signalWeights;
    private final DemoClock clock;
    private final AiGateway claude;
    private final Prewarmer prewarmer;
    private final Executor prewarmExecutor;

    @Value("${sdi.seed-mode:full}")
    private String seedMode;

    public DataSeeder(ManagerRepository managers, CounsellorRepository counsellors,
                      UniversityRepository universities, CourseRepository courses,
                      StudentRepository students, ChatConversationRepository conversations,
                      SignalWeightRepository signalWeights, DemoClock clock, AiGateway claude,
                      Prewarmer prewarmer,
                      @Qualifier("prewarmExecutor") Executor prewarmExecutor) {
        this.managers = managers;
        this.counsellors = counsellors;
        this.universities = universities;
        this.courses = courses;
        this.students = students;
        this.conversations = conversations;
        this.signalWeights = signalWeights;
        this.clock = clock;
        this.claude = claude;
        this.prewarmer = prewarmer;
        this.prewarmExecutor = prewarmExecutor;
    }

    @Override
    public void run(String... args) {
        if (students.count() > 0) {
            log.info("SDI seed: DB already populated ({} students) — skipping seed.", students.count());
            return;
        }
        boolean lite = "lite".equalsIgnoreCase(seedMode);
        List<Archetype> archetypes = lite ? Archetypes.lite() : Archetypes.all();
        log.info("SDI seed: creating the demo world (mode={}, {} students)...", seedMode, archetypes.size());

        List<String> studentIds = createWorld(archetypes);

        if (claude.isAvailable()) {
            log.info("SDI seed: AI Gateway configured — pre-warming {} students with REAL AI "
                    + "(extraction + decision + AI brief), parallelised...", studentIds.size());
            prewarm(studentIds);
        } else {
            log.warn("================================================================================");
            log.warn("AI Gateway not configured — pre-warm SKIPPED. The full world is created "
                    + "(students, universities, transcripts, signals), but decisions/AI briefs will "
                    + "compute LIVE on first view once it is set. No reasoning is fabricated.");
            log.warn("================================================================================");
        }
        log.info("SDI seed: done. Seeded logins are listed in the README / startup banner.");
        logSeededLogins(archetypes);
    }

    /**
     * Persist catalog + people + students (deterministic). Each repository {@code save} is atomic
     * (entity cascades handle insight/messages), so no outer transaction is required here.
     */
    private List<String> createWorld(List<Archetype> archetypes) {
        seedSignalWeights();

        // Catalog.
        List<Course> catalog = new ArrayList<>();
        for (CatalogSeed.CatalogEntry entry : CatalogSeed.build()) {
            University u = universities.save(entry.university());
            for (Course c : entry.courses()) {
                c.setUniversity(u);
                catalog.add(courses.save(c));
            }
        }

        // People: 1 manager, 3 counsellors (1 finance), each with a seeded login email.
        Manager manager = new Manager();
        manager.setName("Priya Menon");
        manager.setEmail("priya.manager@sdi.demo");
        managers.save(manager);

        Counsellor c1 = counsellor("Rahul Verma", "rahul.counsellor@sdi.demo", Role.COUNSELLOR, manager);
        Counsellor c2 = counsellor("Neha Sharma", "neha.counsellor@sdi.demo", Role.COUNSELLOR, manager);
        Counsellor finance = counsellor("Sameer Khan", "sameer.finance@sdi.demo",
                Role.FINANCE_COUNSELLOR, manager);
        List<Counsellor> roster = List.of(c1, c2, finance);

        // Students.
        List<String> ids = new ArrayList<>();
        int i = 0;
        for (Archetype arch : archetypes) {
            Random rng = new Random(RNG_SEED + arch.key().hashCode());
            Student student = new Student();
            student.setName(arch.name());
            student.setEmail(arch.email());
            student.setPhone("+9198" + (10000000 + rng.nextInt(89999999)));
            student.setStage(arch.stage());
            student.setLeadQuality(arch.leadQuality());
            student.setTargetCountry(arch.targetCountry());
            student.setTargetCourse(arch.targetCourse());
            student.setBudgetLpa(arch.budgetLpa());
            // Finance-blocker students go to the finance counsellor; others round-robin.
            Counsellor owner = "financial_concern".equals(arch.key())
                    || "scholarship_seeker".equals(arch.key())
                    ? finance : roster.get(i % 2);
            student.setCounsellor(owner);

            LocalDate today = clock.today();
            JourneyGenerator.generate(student, today, rng);
            EventEmitter.emit(student, arch, catalog, today, rng);

            StudentInsight insight = ConversationScript.seedInsight(student, arch, today, rng);
            student.setInsight(insight);

            Student saved = students.save(student);

            ChatConversation conv = ConversationScript.buildConversation(saved, arch, today, rng);
            conversations.save(conv);

            ids.add(saved.getId());
            i++;
        }
        return ids;
    }

    private void prewarm(List<String> studentIds) {
        LocalDate today = clock.today();
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (String id : studentIds) {
            futures.add(CompletableFuture.runAsync(() -> prewarmer.prewarmOne(id, today), prewarmExecutor));
        }
        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        } catch (RuntimeException e) {
            log.warn("SDI seed: some pre-warm tasks failed: {} (decisions will recompute live).",
                    e.getMessage());
        }
    }

    private Counsellor counsellor(String name, String email, Role role, Manager manager) {
        Counsellor c = new Counsellor();
        c.setName(name);
        c.setEmail(email);
        c.setRole(role);
        c.setManager(manager);
        return counsellors.save(c);
    }

    private void seedSignalWeights() {
        Map<String, Double> defaults = SignalWeightProvider.defaults();
        defaults.forEach((signal, weight) -> {
            if (signalWeights.findBySignal(signal).isEmpty()) {
                SignalWeight w = new SignalWeight();
                w.setSignal(signal);
                w.setWeight(weight);
                signalWeights.save(w);
            }
        });
    }

    private void logSeededLogins(List<Archetype> archetypes) {
        StringBuilder sb = new StringBuilder("\nSeeded logins (email-only):\n");
        sb.append("  MANAGER     : priya.manager@sdi.demo\n");
        sb.append("  COUNSELLOR  : rahul.counsellor@sdi.demo, neha.counsellor@sdi.demo\n");
        sb.append("  FINANCE     : sameer.finance@sdi.demo\n");
        sb.append("  STUDENTS    :\n");
        for (Archetype a : archetypes) {
            sb.append("    - ").append(a.email()).append("  (").append(a.name()).append(")\n");
        }
        log.info(sb.toString());
    }
}
