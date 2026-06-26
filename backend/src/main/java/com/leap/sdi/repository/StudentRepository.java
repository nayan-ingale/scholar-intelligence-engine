package com.leap.sdi.repository;

import com.leap.sdi.entity.Student;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, String> {

    /**
     * Loads the student + its singleton {@code insight} (a {@code @OneToOne}) in one query for the
     * engine. The many-valued signal collections are intentionally NOT join-fetched here: fetching
     * more than one {@code List} ("bag") in a single query throws Hibernate's
     * {@code MultipleBagFetchException}. Instead they load lazily in batches via
     * {@code hibernate.default_batch_fetch_size} (see {@code application.yml}) — which avoids N+1
     * without the multi-bag crash. Callers read these collections inside a read transaction.
     */
    @EntityGraph(attributePaths = {"insight"})
    Optional<Student> findWithSignalsById(String id);

    /**
     * Load all students with their insight in one query (brief — avoids N+1 on insight).
     * Explicit {@code @Query}: the name has no {@code By} clause, so Spring Data would otherwise
     * try (and fail) to derive a query from "AllWithInsight". The {@code @EntityGraph} fetches the
     * {@code insight} association eagerly on top of this query.
     */
    @Query("SELECT s FROM Student s")
    @EntityGraph(attributePaths = {"insight"})
    List<Student> findAllWithInsight();

    /** Students assigned to this counsellor, with insight eager-fetched (drives the Daily Brief queue). */
    @EntityGraph(attributePaths = {"insight"})
    List<Student> findByCounsellorId(String counsellorId);

    /** Returns students assigned to this counsellor OR with no counsellor set (unassigned). */
    List<Student> findByCounsellorIdOrCounsellorIsNull(String counsellorId);

    Optional<Student> findByEmail(String email);
}
