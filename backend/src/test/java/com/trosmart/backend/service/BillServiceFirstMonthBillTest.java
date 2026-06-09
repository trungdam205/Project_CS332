package com.trosmart.backend.service;

import com.trosmart.backend.entity.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class BillServiceFirstMonthBillTest extends BaseBillServiceTest {

    @Test
    public void testFirstMonthBillIncludesDeposit() {
        LocalDate startDate = LocalDate.now();
        int billingMonth = startDate.getMonthValue();
        int billingYear = startDate.getYear();
        BigDecimal depositAmount = new BigDecimal("2000000");

        Room[] outRoom = new Room[1];
        Contract contract = setupPropertyRoomAndContract(startDate, depositAmount, outRoom);
        Room room = outRoom[0];

        // Generate bill for the first month
        BigDecimal elecCurrent = new BigDecimal("100");
        BigDecimal waterCurrent = new BigDecimal("10");
        BigDecimal elecPrevious = BigDecimal.ZERO;
        BigDecimal waterPrevious = BigDecimal.ZERO;

        MonthlyBill bill = billService.generateBillFromRecord(
                room.getRoomId(), billingMonth, billingYear,
                elecCurrent, waterCurrent, elecPrevious, waterPrevious, null
        );

        assertNotNull(bill);
        assertNotNull(bill.getDepositAmount());
        assertEquals(0, depositAmount.compareTo(bill.getDepositAmount()), "Deposit amount should be included in the bill response");

        // Verify total amount calculations: room base price + elec bill + water bill + deposit (amenity is 0 here)
        BigDecimal expectedElecBill = new BigDecimal("3500").multiply(elecCurrent); // elec price * usage = 3500 * 100 = 350000
        BigDecimal expectedWaterBill = new BigDecimal("15000").multiply(waterCurrent); // water price * usage = 15000 * 10 = 150000
        BigDecimal expectedRoomBill = room.getBasePrice(); // 2500000
        BigDecimal expectedTotal = expectedRoomBill.add(expectedElecBill).add(expectedWaterBill).add(depositAmount); // 2500000 + 350000 + 150000 + 2000000 = 5000000

        assertEquals(0, expectedTotal.compareTo(bill.getTotalAmount()), "Total bill amount should include the security deposit");
    }
}
