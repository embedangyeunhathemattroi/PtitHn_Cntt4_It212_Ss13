package com.example.ptit_hn_cntt4_it212_ss13.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoctorDTO {
    private Long id;
    private Long userId;
    private String fullName;
    private String phone;
    private String email;
    private String specialty;
    private String qualification;
    private Double consultationFee;
}
