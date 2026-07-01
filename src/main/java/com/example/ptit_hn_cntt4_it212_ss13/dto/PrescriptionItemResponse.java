package com.example.ptit_hn_cntt4_it212_ss13.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrescriptionItemResponse {
    private Long id;
    private Long drugId;
    private String drugName;
    private String unit;
    private String strength;
    private Integer quantity;
    private String dosageInstruction;
}
