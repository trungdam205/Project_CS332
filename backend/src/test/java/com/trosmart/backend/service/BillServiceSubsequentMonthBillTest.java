package com.trosmart.backend.service;

import com.trosmart.backend.entity.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class BillServiceSubsequentMonthBillTest extends BaseBillServiceTest {

    @Test
    public void testSubsequentMonthBillExcludesDeposit() {
        // Contract starts 2 months ago
        LocalDate startDate = LocalDate.now().minusMonths(2);
        // Bill is for the current month
        int billingMonth = LocalDate.now().getMonthValue();
        int billingYear = LocalDate.now().getYear();
        BigDecimal depositAmount = new BigDecimal("2000000");

        Room[] outRoom = new Room[1];
        Contract contract = setupPropertyRoomAndContract(startDate, depositAmount, outRoom);
        Room room = outRoom[0];

        // Generate bill for subsequent month
        BigDecimal elecCurrent = new BigDecimal("100");
        BigDecimal waterCurrent = new BigDecimal("10");
        BigDecimal elecPrevious = BigDecimal.ZERO;
        BigDecimal waterPrevious = BigDecimal.ZERO;

        MonthlyBill bill = billService.generateBillFromRecord(
                room.getRoomId(), billingMonth, billingYear,
                elecCurrent, waterCurrent, elecPrevious, waterPrevious, null
        );

        assertNotNull(bill);
        assertNull(bill.getDepositAmount(), "Deposit amount should not be present in subsequent bills");

        // Verify total amount calculations: room base price + elec bill + water bill (excludes deposit)
        BigDecimal expectedElecBill = new BigDecimal("3500").multiply(elecCurrent); // 350000
        BigDecimal expectedWaterBill = new BigDecimal("15000").multiply(waterCurrent); // 150000
        BigDecimal expectedRoomBill = room.getBasePrice(); // 2500000
        BigDecimal expectedTotal = expectedRoomBill.add(expectedElecBill).add(expectedWaterBill); // 2500000 + 350000 + 150000 = 3000000

        assertEquals(0, expectedTotal.compareTo(bill.getTotalAmount()), "Total bill amount should exclude the security deposit");
    }
}
