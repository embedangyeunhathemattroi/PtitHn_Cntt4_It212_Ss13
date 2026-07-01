package com.example.ptit_hn_cntt4_it212_ss13.controller;

import com.example.ptit_hn_cntt4_it212_ss13.config.RequireRole;
import com.example.ptit_hn_cntt4_it212_ss13.config.UserContext;
import com.example.ptit_hn_cntt4_it212_ss13.dto.AppointmentRequest;
import com.example.ptit_hn_cntt4_it212_ss13.dto.AppointmentResponse;
import com.example.ptit_hn_cntt4_it212_ss13.model.User;
import com.example.ptit_hn_cntt4_it212_ss13.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    @PostMapping
    @RequireRole("PATIENT")
    public ResponseEntity<AppointmentResponse> bookAppointment(@Valid @RequestBody AppointmentRequest request) {
        User currentUser = UserContext.getCurrentUser();
        AppointmentResponse response = appointmentService.createAppointment(request, currentUser);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/my")
    @RequireRole({"PATIENT", "DOCTOR", "RECEPTIONIST"})
    public ResponseEntity<List<AppointmentResponse>> getMyAppointments() {
        User currentUser = UserContext.getCurrentUser();
        List<AppointmentResponse> responses = appointmentService.getMyAppointments(currentUser);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/all")
    @RequireRole("RECEPTIONIST")
    public ResponseEntity<List<AppointmentResponse>> getAllAppointments() {
        List<AppointmentResponse> responses = appointmentService.getAllAppointments();
        return ResponseEntity.ok(responses);
    }

    @PutMapping("/{id}/approve")
    @RequireRole("RECEPTIONIST")
    public ResponseEntity<AppointmentResponse> approveAppointment(@PathVariable Long id) {
        AppointmentResponse response = appointmentService.approveAppointment(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/cancel")
    @RequireRole({"PATIENT", "RECEPTIONIST"})
    public ResponseEntity<AppointmentResponse> cancelAppointment(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        User currentUser = UserContext.getCurrentUser();
        String reason = body != null ? body.get("reason") : "Hủy lịch hẹn";
        AppointmentResponse response = appointmentService.cancelAppointment(id, reason, currentUser);
        return ResponseEntity.ok(response);
    }
}
