package com.trosmart.backend.service;

import com.trosmart.backend.entity.MonthlyBill;
import com.trosmart.backend.entity.Record;
import com.trosmart.backend.repository.MonthlyBillRepository;
import com.trosmart.backend.repository.RecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class BillService {

    private final RecordRepository recordRepository;
    private final MonthlyBillRepository monthlyBillRepository;

    @Transactional
    public MonthlyBill generateBillFromRecord(Long roomId, Integer month, Integer year) {
        // 1. Lấy bản ghi số điện nước đã lưu từ trước
        Record record = recordRepository.findByRoomIdAndBillingMonthAndBillingYear(roomId, month, year)
                .orElseThrow(() -> new RuntimeException("Tháng " + month + "/" + year + " của phòng này chưa được nhập chỉ số!"));

        // 2. TÍNH LƯỢNG TIÊU THỤ (Fix lỗi trống cột elec_amount và water_amount)
        BigDecimal elecUsage = record.getElecCurrent().subtract(record.getElecPrevious());
        BigDecimal waterUsage = record.getWaterCurrent().subtract(record.getWaterPrevious());

        // 3. LOGIC TÍNH TIỀN ĐIỆN
        BigDecimal elecBill;
        if (record.getAppliedNormalPrice() != null && record.getAppliedNormalPrice().compareTo(BigDecimal.ZERO) > 0) {
            elecBill = record.getAppliedNormalPrice();
        } else {
            elecBill = record.getElecAmount().multiply(elecUsage);
        }

        // 4. LOGIC TÍNH TIỀN NƯỚC
        BigDecimal waterBill = record.getWaterAmount().multiply(waterUsage);

        // 5. Chi phí cố định khác
        BigDecimal aminityBill = new BigDecimal("150000.00");
        // Room monthly rent: use applied_normal_price from the Record (schema stores base price in Room or applied in Record)
        BigDecimal roomBill = record.getAppliedNormalPrice() != null ? record.getAppliedNormalPrice() : BigDecimal.ZERO;

        // Tổng tiền hóa đơn tháng
        BigDecimal totalAmount = roomBill.add(elecBill).add(waterBill).add(aminityBill);

        // 6. Build Entity - Đảm bảo truyền đủ các trường Amount tiêu thụ xuống DB
        MonthlyBill bill = MonthlyBill.builder()
                .recordId(record.getRecordId())
                .billingDate(LocalDate.now())
                .roomBill(roomBill)
                .elecBill(elecBill)
                .waterBill(waterBill)
                .amenityBill(aminityBill)
                .totalAmount(totalAmount)
                .status("unpaid")
                .build();

        return monthlyBillRepository.save(bill);
    }
}