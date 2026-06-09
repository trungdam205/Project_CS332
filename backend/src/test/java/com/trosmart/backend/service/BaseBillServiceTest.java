package com.trosmart.backend.service;

import com.trosmart.backend.entity.*;
import com.trosmart.backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@SpringBootTest
@Transactional
public abstract class BaseBillServiceTest {

    @Autowired
    protected BillService billService;

    @Autowired
    protected MonthlyBillRepository monthlyBillRepository;

    @Autowired
    protected RecordRepository recordRepository;

    @Autowired
    protected RoomRepository roomRepository;

    @Autowired
    protected ContractRepository contractRepository;

    @Autowired
    protected PropertyRepository propertyRepository;

    @Autowired
    protected UserRepository userRepository;

    protected Contract setupPropertyRoomAndContract(LocalDate startDate, BigDecimal depositAmount, Room[] outRoom) {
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
}
