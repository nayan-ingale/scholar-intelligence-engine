package com.leap.sdi.service;

import com.leap.sdi.common.ApiException;
import com.leap.sdi.common.enums.Role;
import com.leap.sdi.common.enums.Stage;
import com.leap.sdi.dto.response.LoginResponse;
import com.leap.sdi.entity.Counsellor;
import com.leap.sdi.entity.Manager;
import com.leap.sdi.entity.Student;
import com.leap.sdi.repository.CounsellorRepository;
import com.leap.sdi.repository.ManagerRepository;
import com.leap.sdi.repository.StudentRepository;
import com.leap.sdi.security.JwtService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Email-only seeded login (LLD §15): resolve the email across Student / Counsellor / Manager,
 * then issue a role-scoped JWT. No passwords, no user CRUD (demo-grade).
 */
@Service
public class AuthService {

    private final StudentRepository students;
    private final CounsellorRepository counsellors;
    private final ManagerRepository managers;
    private final JwtService jwt;

    public AuthService(StudentRepository students, CounsellorRepository counsellors,
                       ManagerRepository managers, JwtService jwt) {
        this.students = students;
        this.counsellors = counsellors;
        this.managers = managers;
        this.jwt = jwt;
    }

    @Transactional
    public LoginResponse login(String email) {
        String normalized = email == null ? "" : email.trim();
        if (normalized.isBlank()) {
            throw ApiException.badRequest("Email is required");
        }
        Student student = students.findByEmail(normalized).orElse(null);
        if (student != null) {
            return issue(student.getId(), Role.STUDENT, student.getName());
        }
        Counsellor counsellor = counsellors.findByEmail(normalized).orElse(null);
        if (counsellor != null) {
            Role role = counsellor.getRole() != null ? counsellor.getRole() : Role.COUNSELLOR;
            return issue(counsellor.getId(), role, counsellor.getName());
        }
        Manager manager = managers.findByEmail(normalized).orElse(null);
        if (manager != null) {
            return issue(manager.getId(), Role.MANAGER, manager.getName());
        }
        // Production sign-in: an unknown email is a brand-new STUDENT — create a fresh journey
        // (no signals/profile yet). Their Explore actions + Advisor chat then build the profile
        // live; assigning a counsellor surfaces them in the workspace (closes the loop).
        Student created = createStudent(normalized);
        return issue(created.getId(), Role.STUDENT, created.getName());
    }

    /** Bootstrap a new student for a first-time sign-in (mirrors DataSeeder's minimal shape). */
    private Student createStudent(String email) {
        Student s = new Student();
        s.setName(displayName(email));
        s.setEmail(email);
        s.setStage(Stage.EXPLORING);
        counsellors.findByEmail("rahul.counsellor@sdi.demo")
                .or(() -> counsellors.findAll().stream().findFirst())
                .ifPresent(s::setCounsellor);
        return students.save(s);
    }

    /** "aarav.sharma@gmail.com" → "Aarav Sharma"; falls back to "New Student". */
    private static String displayName(String email) {
        String local = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
        local = local.replaceAll("[._+-]+", " ").trim();
        if (local.isBlank()) {
            return "New Student";
        }
        StringBuilder sb = new StringBuilder();
        for (String word : local.split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            sb.append(Character.toUpperCase(word.charAt(0)))
              .append(word.length() > 1 ? word.substring(1) : "")
              .append(' ');
        }
        return sb.toString().trim();
    }

    private LoginResponse issue(String id, Role role, String name) {
        return new LoginResponse(jwt.issue(id, role, name), role, id, name);
    }
}
