package com.trosmart.backend.integration;

import com.trosmart.backend.dto.request.PropertyCreateRequest;
import com.trosmart.backend.dto.request.RoomCreateRequest;
import com.trosmart.backend.dto.response.PropertyResponse;
import com.trosmart.backend.dto.response.RoomResponse;
import com.trosmart.backend.entity.ElecKind;
import com.trosmart.backend.entity.PropertyType;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class IT01PropertyCreationTest extends BaseIntegrationTest {

    @Test
    public void testIT01_PropertyCreationAndRoomPersistence() throws Exception {
        User owner = userRepository.findActiveByEmail("an.owner@gmail.com").orElseThrow();
        String token = jwtUtil.generateToken(owner.getUserId(), owner.getEmail(), "owner");

        PropertyCreateRequest propReq = new PropertyCreateRequest();
        propReq.setOwnerId(owner.getUserId());
        propReq.setName("New Test Property");
        propReq.setStreet("123 Test St");
        propReq.setWard("Test Ward");
        propReq.setDistrict("Test District");
        propReq.setCity("Hanoi");
        propReq.setLatitude(new BigDecimal("21.0123456"));
        propReq.setLongitude(new BigDecimal("105.1234567"));
        propReq.setType(PropertyType.house);
        propReq.setBasePrice(new BigDecimal("3000000"));
        propReq.setWaterPriceM3(new BigDecimal("15000"));
        propReq.setElecKind(ElecKind.residental);
        propReq.setElecPriceKwh(new BigDecimal("3500"));

        String propResponseJson = mockMvc.perform(post("/api/v1/properties")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(propReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        PropertyResponse createdProp = objectMapper.readValue(propResponseJson, PropertyResponse.class);
        assertNotNull(createdProp.getPropertyId());

        RoomCreateRequest roomReq = new RoomCreateRequest();
        roomReq.setPropertyId(createdProp.getPropertyId());
        roomReq.setRoomNumber("TEST-ROOM-101");
        roomReq.setAreaSqm(new BigDecimal("25.5"));
        roomReq.setMaxCapacity(3);
        roomReq.setBasePrice(new BigDecimal("3500000"));
        roomReq.setWaterPriceM3(new BigDecimal("15000"));
        roomReq.setElecPriceKwh(new BigDecimal("3500"));
        roomReq.setElecKind(ElecKind.elec_normal);

        String roomResponseJson = mockMvc.perform(post("/api/v1/rooms")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        RoomResponse createdRoom = objectMapper.readValue(roomResponseJson, RoomResponse.class);
        assertNotNull(createdRoom.getRoomId());
        assertEquals("TEST-ROOM-101", createdRoom.getRoomNumber());

        Room persistedRoom = roomRepository.findById(createdRoom.getRoomId()).orElseThrow();
        assertEquals(createdProp.getPropertyId(), persistedRoom.getProperty().getPropertyId());
        assertEquals(0, new BigDecimal("21.0123456").compareTo(persistedRoom.getProperty().getLatitude()));
    }
}
