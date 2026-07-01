package com.example.ptit_hn_cntt4_it212_ss13.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AppointmentRequest {
    @NotNull(message = "Mã bác sĩ không được để trống")
    private Long doctorId;

    @NotNull(message = "Thời gian khám không được để trống")
    private LocalDateTime appointmentTime;

    private String symptoms;
}
