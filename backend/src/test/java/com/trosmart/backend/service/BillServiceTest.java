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

    @Test
    public void testRejectBillResetProofUrlAndPaidAt() {
        // Fetch an existing record to avoid foreign key constraints
        List<com.trosmart.backend.entity.Record> records = recordRepository.findAll();
        com.trosmart.backend.entity.Record record;
        if (records.isEmpty()) {
            User owner = userRepository.findActiveByEmail("an.owner@gmail.com").orElseThrow();
            User tenant = userRepository.findActiveByEmail("mai.tenant@gmail.com").orElseThrow();

            Property property = new Property();
            property.setOwnerId(owner.getUserId());
            property.setName("Dummy Prop");
            property.setStreet("Street");
            property.setWard("Ward");
            property.setDistrict("District");
            property.setCity("City");
            property.setType(PropertyType.house);
            property.setWaterPriceM3(new BigDecimal("15000"));
            property.setElecKind(ElecKind.residental);
            property.setElecPriceKwh(new BigDecimal("3500"));
            property = propertyRepository.save(property);

            Room room = new Room();
            room.setProperty(property);
            room.setRoomNumber("ROOM-DUMMY");
            room.setAreaSqm(new BigDecimal("20.0"));
            room.setMaxCapacity(2);
            room.setBasePrice(new BigDecimal("2500000"));
            room.setElecPriceKwh(new BigDecimal("3500"));
            room.setWaterPriceM3(new BigDecimal("15000"));
            room.setElecKind(ElecKind.elec_normal);
            room.setStatus(RoomStatus.available);
            room = roomRepository.save(room);

            Contract contract = new Contract();
            contract.setRoomId(room.getRoomId());
            contract.setTenantId(tenant.getUserId());
            contract.setOwnerId(owner.getUserId());
            contract.setStartDate(LocalDate.now());
            contract.setEndDate(LocalDate.now().plusMonths(12));
            contract.setDepositAmount(new BigDecimal("2000000"));
            contract.setStatus("active");
            contract.setUpdatedAt(LocalDateTime.now());
            contract = contractRepository.save(contract);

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
