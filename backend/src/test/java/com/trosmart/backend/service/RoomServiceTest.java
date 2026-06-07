package com.trosmart.backend.service;

import com.trosmart.backend.dto.request.RoomCreateRequest;
import com.trosmart.backend.dto.response.RoomResponse;
import com.trosmart.backend.entity.ElecKind;
import com.trosmart.backend.entity.Property;
import com.trosmart.backend.repository.PropertyRepository;
import com.trosmart.backend.repository.RoomRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class RoomServiceTest {

    @Autowired
    private RoomService roomService;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Test
    public void testCreateRoomDuplicateNumberThrowsException() {
        // Fetch an existing property from seeded database
        List<Property> properties = propertyRepository.findAll();
        assertFalse(properties.isEmpty(), "Properties list should not be empty");
        Property property = properties.get(0);

        // Define a unique room number for testing
        String duplicateRoomNumber = "TEST-999-DUP";

        // Create the first room
        RoomCreateRequest request1 = new RoomCreateRequest();
        request1.setPropertyId(property.getPropertyId());
        request1.setRoomNumber(duplicateRoomNumber);
        request1.setAreaSqm(new BigDecimal("25.0"));
        request1.setMaxCapacity(2);
        request1.setBasePrice(new BigDecimal("3000000"));
        request1.setWaterPriceM3(new BigDecimal("20000"));
        request1.setElecPriceKwh(BigDecimal.ZERO);
        request1.setElecKind(ElecKind.elec_normal);

        RoomResponse response1 = roomService.createRoom(request1);
        assertNotNull(response1);
        assertEquals(duplicateRoomNumber, response1.getRoomNumber());

        // Attempt to create a duplicate room in the same property
        RoomCreateRequest request2 = new RoomCreateRequest();
        request2.setPropertyId(property.getPropertyId());
        request2.setRoomNumber(duplicateRoomNumber); // Same number
        request2.setAreaSqm(new BigDecimal("30.0"));
        request2.setMaxCapacity(3);
        request2.setBasePrice(new BigDecimal("4000000"));
        request2.setWaterPriceM3(new BigDecimal("20000"));
        request2.setElecPriceKwh(BigDecimal.ZERO);
        request2.setElecKind(ElecKind.elec_normal);

        // Verify that duplicate creation throws RuntimeException
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            roomService.createRoom(request2);
        });

        assertEquals("Tên phòng đã tồn tại", exception.getMessage());
    }
}
