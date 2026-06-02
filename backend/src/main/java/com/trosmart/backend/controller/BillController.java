package com.trosmart.backend.controller;

import com.trosmart.backend.entity.MonthlyBill;
import com.trosmart.backend.service.BillService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    // URL: POST http://localhost:8080/api/bills/generate-from-record?roomId=2&month=5&year=2026
    @PostMapping("/generate-from-record")
    public ResponseEntity<MonthlyBill> generateBillFromRecord(
            @RequestParam Long roomId,
            @RequestParam Integer month,
            @RequestParam Integer year) {
        MonthlyBill bill = billService.generateBillFromRecord(roomId, month, year);
        return ResponseEntity.ok(bill);
    }
}