package com.leap.sie.controller;

import com.leap.sie.dto.response.StudentDetailResponse;
import com.leap.sie.service.StudentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Counsellor student detail (LLD §8): {@code GET /students/{id}} → profile, journey, timeline,
 * signals, decision, AI Brief, previous outcomes. COUNSELLOR / FINANCE_COUNSELLOR.
 */
@RestController
@RequestMapping("/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/{id}")
    public StudentDetailResponse detail(@PathVariable String id) {
        return studentService.detail(id);
    }
}
