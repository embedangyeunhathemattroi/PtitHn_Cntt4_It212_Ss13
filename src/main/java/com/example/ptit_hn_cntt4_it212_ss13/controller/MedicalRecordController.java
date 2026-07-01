package com.example.ptit_hn_cntt4_it212_ss13.controller;

import com.example.ptit_hn_cntt4_it212_ss13.config.RequireRole;
import com.example.ptit_hn_cntt4_it212_ss13.config.UserContext;
import com.example.ptit_hn_cntt4_it212_ss13.dto.MedicalRecordRequest;
import com.example.ptit_hn_cntt4_it212_ss13.dto.MedicalRecordResponse;
import com.example.ptit_hn_cntt4_it212_ss13.model.User;
import com.example.ptit_hn_cntt4_it212_ss13.service.MedicalRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medical-records")
@RequiredArgsConstructor
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;

    @PostMapping
    @RequireRole("DOCTOR")
    public ResponseEntity<MedicalRecordResponse> createRecord(@Valid @RequestBody MedicalRecordRequest request) {
        User currentUser = UserContext.getCurrentUser();
        MedicalRecordResponse response = medicalRecordService.createMedicalRecord(request, currentUser);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/my")
    @RequireRole({"PATIENT", "DOCTOR", "RECEPTIONIST"})
    public ResponseEntity<List<MedicalRecordResponse>> getMyRecords() {
        User currentUser = UserContext.getCurrentUser();
        List<MedicalRecordResponse> responses = medicalRecordService.getMyMedicalRecords(currentUser);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    @RequireRole({"PATIENT", "DOCTOR", "RECEPTIONIST"})
    public ResponseEntity<MedicalRecordResponse> getRecordDetails(@PathVariable Long id) {
        User currentUser = UserContext.getCurrentUser();
        MedicalRecordResponse response = medicalRecordService.getMedicalRecordDetails(id, currentUser);
        return ResponseEntity.ok(response);
    }
}
