package com.trosmart.backend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trosmart.backend.entity.*;
import com.trosmart.backend.repository.*;
import com.trosmart.backend.service.BillService;
import com.trosmart.backend.service.ContractService;
import com.trosmart.backend.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class BaseIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JwtUtil jwtUtil;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected PropertyRepository propertyRepository;

    @Autowired
    protected RoomRepository roomRepository;

    @Autowired
    protected PostRepository postRepository;

    @Autowired
    protected MonthlyBillRepository monthlyBillRepository;

    @Autowired
    protected NotificationRepository notificationRepository;

    @Autowired
    protected ContractRepository contractRepository;

    @Autowired
    protected BillService billService;

    @Autowired
    protected ContractService contractService;

    @jakarta.persistence.PersistenceContext
    protected jakarta.persistence.EntityManager entityManager;

    protected Room createTestPropertyAndRoom() {
        User owner = userRepository.findActiveByEmail("an.owner@gmail.com").orElseThrow();

        // Create Property
        Property property = new Property();
        property.setOwnerId(owner.getUserId());
        property.setName("Integration Test Property " + System.nanoTime());
        property.setStreet("Street " + System.nanoTime());
        property.setWard("Ward");
        property.setDistrict("District");
        property.setCity("City");
        property.setType(PropertyType.house);
        property.setBasePrice(new BigDecimal("2500000"));
        property.setWaterPriceM3(new BigDecimal("15000"));
        property.setElecKind(ElecKind.residental);
        property.setElecPriceKwh(new BigDecimal("3500"));
        property = propertyRepository.save(property);

        // Create Room
        Room room = new Room();
        room.setProperty(property);
        room.setRoomNumber("ROOM-" + (System.nanoTime() % 100000));
        room.setAreaSqm(new BigDecimal("20.0"));
        room.setMaxCapacity(2);
        room.setBasePrice(new BigDecimal("2500000"));
        room.setElecPriceKwh(new BigDecimal("3500"));
        room.setWaterPriceM3(new BigDecimal("15000"));
        room.setElecKind(ElecKind.elec_normal);
        room.setStatus(RoomStatus.available);
        room.setUpdatedAt(LocalDateTime.now());
        return roomRepository.save(room);
    }
}
