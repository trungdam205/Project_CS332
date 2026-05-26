package com.trosmart.backend.controller;

import com.trosmart.backend.dto.request.RecordRequest;
import com.trosmart.backend.model.MonthlyBill;
import com.trosmart.backend.service.BillService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    // 1. API Nhập chỉ số điện nước và tự động tạo hóa đơn tiền nhà tổng hợp
    // URL: POST http://localhost:8080/api/bills/generate
    @PostMapping("/generate")
    public ResponseEntity<MonthlyBill> inputRecordAndGenerateBill(@RequestBody RecordRequest request) {
        MonthlyBill bill = billService.inputRecordAndGenerateBill(request);
        return ResponseEntity.ok(bill);
    }
}