package com.leap.sie.controller;

import com.leap.sie.dto.request.BookingRequest;
import com.leap.sie.security.CurrentUser;
import com.leap.sie.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Booking → the hand-off (LLD §8): {@code POST /booking} returns {appointment, decision, aiBrief}.
 * STUDENT role; the student id comes from the JWT principal.
 */
@RestController
@RequestMapping("/booking")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public BookingService.BookingResult book(@AuthenticationPrincipal CurrentUser user,
                                             @Valid @RequestBody BookingRequest request) {
        return bookingService.book(user.principalId(), request.slot(), request.type());
    }
}
