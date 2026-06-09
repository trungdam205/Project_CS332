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

    @Test
    public void testSearchFilterByPriceRange() {
        // Fetch an existing property from seeded database
        List<Property> properties = propertyRepository.findAll();
        assertFalse(properties.isEmpty(), "Properties list should not be empty");
        Property property = properties.get(0);

        // Create 3 rooms with different prices: 1,500,000, 3,000,000, and 4,500,000
        BigDecimal price1 = new BigDecimal("1500000");
        BigDecimal price2 = new BigDecimal("3000000");
        BigDecimal price3 = new BigDecimal("4500000");

        RoomCreateRequest req1 = new RoomCreateRequest();
        req1.setPropertyId(property.getPropertyId());
        req1.setRoomNumber("R-1500-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        req1.setAreaSqm(new BigDecimal("20.0"));
        req1.setMaxCapacity(2);
        req1.setBasePrice(price1);
        req1.setWaterPriceM3(new BigDecimal("20000"));
        req1.setElecPriceKwh(BigDecimal.ZERO);
        req1.setElecKind(ElecKind.elec_normal);
        RoomResponse r1 = roomService.createRoom(req1);

        RoomCreateRequest req2 = new RoomCreateRequest();
        req2.setPropertyId(property.getPropertyId());
        req2.setRoomNumber("R-3000-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        req2.setAreaSqm(new BigDecimal("25.0"));
        req2.setMaxCapacity(3);
        req2.setBasePrice(price2);
        req2.setWaterPriceM3(new BigDecimal("20000"));
        req2.setElecPriceKwh(BigDecimal.ZERO);
        req2.setElecKind(ElecKind.elec_normal);
        RoomResponse r2 = roomService.createRoom(req2);

        RoomCreateRequest req3 = new RoomCreateRequest();
        req3.setPropertyId(property.getPropertyId());
        req3.setRoomNumber("R-4500-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        req3.setAreaSqm(new BigDecimal("30.0"));
        req3.setMaxCapacity(4);
        req3.setBasePrice(price3);
        req3.setWaterPriceM3(new BigDecimal("20000"));
        req3.setElecPriceKwh(BigDecimal.ZERO);
        req3.setElecKind(ElecKind.elec_normal);
        RoomResponse r3 = roomService.createRoom(req3);

        // Search with minPrice=2000000, maxPrice=4000000
        Long minPrice = 2000000L;
        Long maxPrice = 4000000L;
        List<RoomResponse> searchResults = roomService.searchRooms(null, null, null, minPrice, maxPrice, null, null, null);

        // Assertions
        assertNotNull(searchResults);

        boolean hasR1 = searchResults.stream().anyMatch(r -> r.getRoomId().equals(r1.getRoomId()));
        boolean hasR2 = searchResults.stream().anyMatch(r -> r.getRoomId().equals(r2.getRoomId()));
        boolean hasR3 = searchResults.stream().anyMatch(r -> r.getRoomId().equals(r3.getRoomId()));

        assertFalse(hasR1, "Room with price 1,500,000 should be excluded (below minPrice)");
        assertTrue(hasR2, "Room with price 3,000,000 should be included (within range)");
        assertFalse(hasR3, "Room with price 4,500,000 should be excluded (above maxPrice)");

        // Verify that all returned rooms in search results actually fall within the price range
        for (RoomResponse res : searchResults) {
            BigDecimal price = res.getBasePrice();
            if (price != null) {
                assertTrue(price.longValue() >= minPrice, "Room price should be >= minPrice");
                assertTrue(price.longValue() <= maxPrice, "Room price should be <= maxPrice");
            }
        }
    }

    @Test
    public void testSearchFilterPriceMin0() {
        // Fetch an existing property from seeded database
        List<Property> properties = propertyRepository.findAll();
        assertFalse(properties.isEmpty(), "Properties list should not be empty");
        Property property = properties.get(0);

        // Create a room with base price 1,500,000
        RoomCreateRequest request = new RoomCreateRequest();
        request.setPropertyId(property.getPropertyId());
        request.setRoomNumber("R-MIN0-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        request.setAreaSqm(new BigDecimal("20.0"));
        request.setMaxCapacity(2);
        request.setBasePrice(new BigDecimal("1500000"));
        request.setWaterPriceM3(new BigDecimal("20000"));
        request.setElecPriceKwh(BigDecimal.ZERO);
        request.setElecKind(ElecKind.elec_normal);
        RoomResponse room = roomService.createRoom(request);

        // Search with minPrice=0, maxPrice=5,000,000
        List<RoomResponse> searchResults = roomService.searchRooms(null, null, null, 0L, 5000000L, null, null, null);
        assertNotNull(searchResults);
        assertTrue(searchResults.stream().anyMatch(r -> r.getRoomId().equals(room.getRoomId())), 
                   "Room priced at 1,500,000 should be returned when filtering from 0 to 5,000,000");
    }

    @Test
    public void testSearchFilterPriceNegative() {
        // Search with negative minPrice should throw IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> {
            roomService.searchRooms(null, null, null, -1L, 5000000L, null, null, null);
        });
    }

    @Test
    public void testSearchFilterMinGreaterThanMax() {
        // Search with minPrice > maxPrice should throw IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> {
            roomService.searchRooms(null, null, null, 6000000L, 3000000L, null, null, null);
        });
    }

    @Test
    public void testSearchFilterPriceExactMatch() {
        List<Property> properties = propertyRepository.findAll();
        assertFalse(properties.isEmpty(), "Properties list should not be empty");
        Property property = properties.get(0);

        // Create a room with base price exactly 3,500,000
        RoomCreateRequest request = new RoomCreateRequest();
        request.setPropertyId(property.getPropertyId());
        request.setRoomNumber("R-EX-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        request.setAreaSqm(new BigDecimal("20.0"));
        request.setMaxCapacity(2);
        request.setBasePrice(new BigDecimal("3500000"));
        request.setWaterPriceM3(new BigDecimal("20000"));
        request.setElecPriceKwh(BigDecimal.ZERO);
        request.setElecKind(ElecKind.elec_normal);
        RoomResponse room = roomService.createRoom(request);

        // Search with minPrice=maxPrice=3,500,000
        List<RoomResponse> searchResults = roomService.searchRooms(null, null, null, 3500000L, 3500000L, null, null, null);
        assertNotNull(searchResults);
        assertTrue(searchResults.stream().allMatch(r -> r.getBasePrice().longValue() == 3500000L), 
                   "All returned rooms should be priced exactly at 3,500,000");
        assertTrue(searchResults.stream().anyMatch(r -> r.getRoomId().equals(room.getRoomId())), 
                   "Our created room should be in the search result");
    }

    @Test
    public void testCreateRoomAreaZero() {
        List<Property> properties = propertyRepository.findAll();
        assertFalse(properties.isEmpty(), "Properties list should not be empty");
        Property property = properties.get(0);

        RoomCreateRequest request = new RoomCreateRequest();
        request.setPropertyId(property.getPropertyId());
        request.setRoomNumber("R-ZERO-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        request.setAreaSqm(BigDecimal.ZERO); // 0
        request.setMaxCapacity(2);
        request.setBasePrice(new BigDecimal("3500000"));
        request.setWaterPriceM3(new BigDecimal("20000"));
        request.setElecPriceKwh(BigDecimal.ZERO);
        request.setElecKind(ElecKind.elec_normal);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            roomService.createRoom(request);
        });
        assertEquals("Diện tích phải lớn hơn 0", exception.getMessage());
    }

    @Test
    public void testCreateRoomAreaNegative() {
        List<Property> properties = propertyRepository.findAll();
        assertFalse(properties.isEmpty(), "Properties list should not be empty");
        Property property = properties.get(0);

        RoomCreateRequest request = new RoomCreateRequest();
        request.setPropertyId(property.getPropertyId());
        request.setRoomNumber("R-NEG-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        request.setAreaSqm(new BigDecimal("-5")); // -5
        request.setMaxCapacity(2);
        request.setBasePrice(new BigDecimal("3500000"));
        request.setWaterPriceM3(new BigDecimal("20000"));
        request.setElecPriceKwh(BigDecimal.ZERO);
        request.setElecKind(ElecKind.elec_normal);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            roomService.createRoom(request);
        });
        assertEquals("Diện tích phải lớn hơn 0", exception.getMessage());
    }
}
