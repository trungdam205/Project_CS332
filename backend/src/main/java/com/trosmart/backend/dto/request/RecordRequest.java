package com.trosmart.backend.dto.request;

import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
public class RecordRequest {
    private Long roomId;
    private Integer billingMonth; // Nhận tháng: 1, 2, 3...
    private Integer billingYear;  // Nhận năm: 2026...
    private BigDecimal elecOld;   // Đổi sang BigDecimal
    private BigDecimal elecNew;   // Đổi sang BigDecimal
    private BigDecimal waterOld;  // Đổi sang BigDecimal
    private BigDecimal waterNew;  // Đổi sang BigDecimal
    private BigDecimal appliedElecPrice;  // Đơn giá áp dụng tháng này (Giá dân biến động hoặc giá cố định)
    private BigDecimal appliedWaterPrice; // Đơn giá nước áp dụng
}