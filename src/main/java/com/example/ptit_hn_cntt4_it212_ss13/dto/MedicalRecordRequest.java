package com.example.ptit_hn_cntt4_it212_ss13.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class MedicalRecordRequest {
    @NotNull(message = "Mã cuộc hẹn không được để trống")
    private Long appointmentId;

    @NotBlank(message = "Chẩn đoán không được để trống")
    private String diagnosis;

    private String treatmentPlan;

    private String notes; // For prescription notes

    @Valid
    private List<PrescriptionItemRequest> prescriptionItems;
}
