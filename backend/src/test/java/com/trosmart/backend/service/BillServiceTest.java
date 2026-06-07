package com.trosmart.backend.service;

import com.trosmart.backend.entity.MonthlyBill;
import com.trosmart.backend.repository.MonthlyBillRepository;
import com.trosmart.backend.repository.RecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class BillServiceTest {

    @Autowired
    private BillService billService;

    @Autowired
    private MonthlyBillRepository monthlyBillRepository;

    @Autowired
    private RecordRepository recordRepository;

    @Test
    public void testRejectBillResetProofUrlAndPaidAt() {
        // Fetch an existing record to avoid foreign key constraints
        List<com.trosmart.backend.entity.Record> records = recordRepository.findAll();
        assertFalse(records.isEmpty(), "Records list should not be empty");
        com.trosmart.backend.entity.Record record = records.get(0);

        // Build and save a monthly bill with pending confirmation status and a proof URL
        MonthlyBill bill = MonthlyBill.builder()
                .recordId(record.getRecordId())
                .billingDate(LocalDate.now())
                .roomBill(new BigDecimal("1000000"))
                .elecBill(new BigDecimal("150000"))
                .waterBill(new BigDecimal("80000"))
                .amenityBill(new BigDecimal("30000"))
                .totalAmount(new BigDecimal("1260000"))
                .status("pending_confirm")
                .paymentProofUrl("http://example.com/proof_screenshot.png")
                .build();

        bill = monthlyBillRepository.save(bill);
        assertNotNull(bill.getBillId());
        assertEquals("pending_confirm", bill.getStatus());
        assertEquals("http://example.com/proof_screenshot.png", bill.getPaymentProofUrl());

        // Update bill status back to 'unpaid' (rejection)
        MonthlyBill updatedBill = billService.updateBillStatus(bill.getBillId(), "unpaid", null);

        // Assert that status is unpaid and the proof url / paidAt are cleared to null
        assertEquals("unpaid", updatedBill.getStatus());
        assertNull(updatedBill.getPaymentProofUrl(), "Payment proof URL should be cleared to null upon rejection");
        assertNull(updatedBill.getPaidAt(), "Paid At timestamp should be cleared to null upon rejection");
    }
}
