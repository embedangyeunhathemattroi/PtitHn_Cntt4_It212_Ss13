package com.example.ptit_hn_cntt4_it212_ss13.controller;

import com.example.ptit_hn_cntt4_it212_ss13.config.RequireRole;
import com.example.ptit_hn_cntt4_it212_ss13.config.UserContext;
import com.example.ptit_hn_cntt4_it212_ss13.dto.DoctorDTO;
import com.example.ptit_hn_cntt4_it212_ss13.model.User;
import com.example.ptit_hn_cntt4_it212_ss13.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    @RequireRole({"PATIENT", "DOCTOR", "RECEPTIONIST"})
    public ResponseEntity<User> getProfile() {
        User user = UserContext.getCurrentUser();
        // Clear password from response for security
        user.setPassword(null);
        return ResponseEntity.ok(user);
    }

    @GetMapping("/doctors")
    @RequireRole({"PATIENT", "RECEPTIONIST", "DOCTOR"})
    public ResponseEntity<List<DoctorDTO>> getDoctors() {
        List<DoctorDTO> doctors = userService.getAllDoctors();
        return ResponseEntity.ok(doctors);
    }
}
