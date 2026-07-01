package com.example.ptit_hn_cntt4_it212_ss13.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table("doctors")
public class Doctor {
    @Id
    private Long id;
    private Long userId;
    private String specialty;
    private String qualification;
    private Double consultationFee;
}
