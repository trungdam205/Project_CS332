package com.trosmart.backend.service;

import com.trosmart.backend.entity.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class BillServiceRejectBillTest extends BaseBillServiceTest {

    @Test
    public void testRejectBillResetProofUrlAndPaidAt() {
        // Fetch an existing record to avoid foreign key constraints
        List<com.trosmart.backend.entity.Record> records = recordRepository.findAll();
        com.trosmart.backend.entity.Record record;
        if (records.isEmpty()) {
            Room[] outRoom = new Room[1];
            Contract contract = setupPropertyRoomAndContract(LocalDate.now(), new BigDecimal("2000000"), outRoom);
            Room room = outRoom[0];

            record = com.trosmart.backend.entity.Record.builder()
                    .roomId(room.getRoomId())
                    .contractId(contract.getContractId())
                    .billingMonth(LocalDate.now().getMonthValue())
                    .billingYear(LocalDate.now().getYear())
                    .elecPrevious(BigDecimal.ZERO)
                    .elecCurrent(new BigDecimal("100"))
                    .elecAmount(new BigDecimal("350000"))
                    .waterPrevious(BigDecimal.ZERO)
                    .waterCurrent(new BigDecimal("10"))
                    .waterAmount(new BigDecimal("150000"))
                    .build();
            record = recordRepository.save(record);
        } else {
            record = records.get(0);
        }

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
