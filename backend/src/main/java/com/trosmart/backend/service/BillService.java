package com.trosmart.backend.service;

import com.trosmart.backend.dto.request.RecordRequest;
import com.trosmart.backend.model.Contract;
import com.trosmart.backend.model.MonthlyBill;
import com.trosmart.backend.model.Record;
import com.trosmart.backend.repository.ContractRepository;
import com.trosmart.backend.repository.MonthlyBillRepository;
import com.trosmart.backend.repository.RecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BillService {

    private final RecordRepository recordRepository;
    private final MonthlyBillRepository monthlyBillRepository;
    private final ContractRepository contractRepository;

    @Transactional
    public MonthlyBill inputRecordAndGenerateBill(RecordRequest request) {
        // 1. Kiểm tra phòng có hợp đồng active không để lấy giá thuê gốc
        List<Contract> activeContracts = contractRepository.findByRoomIdAndStatus(request.getRoomId(), "active");
        if (activeContracts.isEmpty()) {
            throw new RuntimeException("Phòng này hiện tại không có hợp đồng active nào để làm hóa đơn!");
        }
        Contract contract = activeContracts.get(0);

        // 2. Tính toán lượng tiêu thụ điện và nước (Current - Previous)
        BigDecimal elecUsage = request.getElecNew().subtract(request.getElecOld());
        BigDecimal waterUsage = request.getWaterNew().subtract(request.getWaterOld());

        if (elecUsage.compareTo(BigDecimal.ZERO) < 0 || waterUsage.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Số điện/nước mới không được nhỏ hơn số cũ!");
        }

        // 3. Tạo bản ghi Record lưu chỉ số
        Record record = Record.builder()
                .roomId(request.getRoomId())
                .contractId(contract.getContractId())
                .billingMonth(request.getBillingMonth())
                .billingYear(request.getBillingYear())
                .elecPrevious(request.getElecOld())
                .elecCurrent(request.getElecNew())
                .elecAmount(elecUsage)
                .waterPrevious(request.getWaterOld())
                .waterCurrent(request.getWaterNew())
                .waterAmount(waterUsage)
                .appliedNormalPrice(request.getAppliedElecPrice()) // Hỗ trợ điện giá dân biến động
                .build();

        Record savedRecord = recordRepository.save(record);

        // 4. Tính toán số tiền hóa đơn
        // Tiền điện = Lượng tiêu thụ * Đơn giá áp dụng (Giá dân hoặc giá dịch vụ cố định từ request)
        BigDecimal elecBill = elecUsage.multiply(request.getAppliedElecPrice());
        // Tiền nước = Lượng tiêu thụ * Đơn giá nước
        BigDecimal waterBill = waterUsage.multiply(request.getAppliedWaterPrice());

        // Phí dịch vụ mặc định cố định (Wifi, vệ sinh...)
        BigDecimal aminityBill = new BigDecimal("150000.00");
        // Tiền phòng lấy từ hợp đồng ra
        BigDecimal roomBill = contract.getRentPricePerMonth();

        // Tổng tiền hóa đơn tháng
        BigDecimal totalAmount = roomBill.add(elecBill).add(waterBill).add(aminityBill);

        // 5. Tạo thực thể hóa đơn MonthlyBill lưu vào DB
        MonthlyBill bill = MonthlyBill.builder()
                .contractId(contract.getContractId())
                .recordId(savedRecord.getRecordId())
                .billingDate(LocalDate.now())
                .roomBill(roomBill)
                .elecBill(elecBill)
                .elecAmount(elecUsage)
                .waterBill(waterBill)
                .waterAmount(waterUsage)
                .aminityBill(aminityBill)
                .totalAmount(totalAmount)
                .status("unpaid")
                .build();

        return monthlyBillRepository.save(bill);
    }
}