package com.example.ptit_hn_cntt4_it212_ss13.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PrescriptionItemRequest {
    @NotNull(message = "Mã thuốc không được để trống")
    private Long drugId;

    @NotNull(message = "Số lượng thuốc không được để trống")
    @Min(value = 1, message = "Số lượng thuốc phải lớn hơn hoặc bằng 1")
    private Integer quantity;

    @NotBlank(message = "Hướng dẫn sử dụng thuốc không được để trống")
    private String dosageInstruction;
}
