package com.trosmart.backend.service;

import com.trosmart.backend.entity.*;
import com.trosmart.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ContractRepository contractRepository;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private UserRepository userRepository;

    private Contract setupPropertyRoomAndContract(LocalDate startDate, BigDecimal depositAmount, Room[] outRoom) {
        User owner = userRepository.findActiveByEmail("an.owner@gmail.com")
                .orElseGet(() -> userRepository.findAll().stream().filter(u -> "owner".equals(u.getRole().getName())).findFirst().orElseThrow());
        User tenant = userRepository.findActiveByEmail("mai.tenant@gmail.com")
                .orElseGet(() -> userRepository.findAll().stream().filter(u -> "tenant".equals(u.getRole().getName())).findFirst().orElseThrow());

        Property property = new Property();
        property.setOwnerId(owner.getUserId());
        property.setName("Test Property");
        property.setStreet("Street");
        property.setWard("Ward");
        property.setDistrict("District");
        property.setCity("City");
        property.setType(PropertyType.apartment);
        property.setWaterPriceM3(new BigDecimal("15000"));
        property.setElecKind(ElecKind.residental);
        property.setElecPriceKwh(new BigDecimal("3500"));
        property = propertyRepository.save(property);

        Room room = new Room();
        room.setProperty(property);
        room.setRoomNumber("R-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        room.setAreaSqm(new BigDecimal("20.0"));
        room.setMaxCapacity(2);
        room.setBasePrice(new BigDecimal("2500000"));
        room.setElecPriceKwh(new BigDecimal("3500"));
        room.setWaterPriceM3(new BigDecimal("15000"));
        room.setElecKind(ElecKind.elec_normal);
        room.setStatus(RoomStatus.available);
        room = roomRepository.save(room);
        outRoom[0] = room;

        Contract contract = new Contract();
        contract.setRoomId(room.getRoomId());
        contract.setTenantId(tenant.getUserId());
        contract.setOwnerId(owner.getUserId());
        contract.setStartDate(startDate);
        contract.setEndDate(startDate.plusMonths(12));
        contract.setDepositAmount(depositAmount);
        contract.setStatus("active");
        contract.setUpdatedAt(LocalDateTime.now());
        return contractRepository.save(contract);
    }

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

    @Test
    public void testBillUtilityReadingZeroConsumption() {
        // Contract starts 2 months ago (subsequent month, so no deposit)
        LocalDate startDate = LocalDate.now().minusMonths(2);
        int billingMonth = LocalDate.now().getMonthValue();
        int billingYear = LocalDate.now().getYear();
        BigDecimal depositAmount = new BigDecimal("2000000");

        Room[] outRoom = new Room[1];
        Contract contract = setupPropertyRoomAndContract(startDate, depositAmount, outRoom);
        Room room = outRoom[0];

        // Generate bill with 0 consumption (currentIndex = previousIndex)
        BigDecimal elecPrevious = new BigDecimal("150");
        BigDecimal elecCurrent = new BigDecimal("150"); // 150 - 150 = 0 units
        BigDecimal waterPrevious = new BigDecimal("25");
        BigDecimal waterCurrent = new BigDecimal("25"); // 25 - 25 = 0 units

        MonthlyBill bill = billService.generateBillFromRecord(
                room.getRoomId(), billingMonth, billingYear,
                elecCurrent, waterCurrent, elecPrevious, waterPrevious, null
        );

        assertNotNull(bill);
        assertEquals(0, BigDecimal.ZERO.compareTo(bill.getElecBill()), "Electricity bill should be 0 for 0 consumption");
        assertEquals(0, BigDecimal.ZERO.compareTo(bill.getWaterBill()), "Water bill should be 0 for 0 consumption");
        assertNull(bill.getDepositAmount(), "Deposit amount should be null");

        // Verify total amount is exactly equal to the room bill only
        BigDecimal expectedTotal = room.getBasePrice(); // 2500000
        assertEquals(0, expectedTotal.compareTo(bill.getTotalAmount()), "Total bill amount should match room base price only");
    }
}
