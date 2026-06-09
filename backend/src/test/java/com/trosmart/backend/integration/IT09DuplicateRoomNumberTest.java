package com.trosmart.backend.integration;

import com.trosmart.backend.dto.request.RoomCreateRequest;
import com.trosmart.backend.entity.ElecKind;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class IT09DuplicateRoomNumberTest extends BaseIntegrationTest {

    @Test
    public void testIT09_DuplicateRoomNumberWithinProperty() throws Exception {
        User owner = userRepository.findActiveByEmail("an.owner@gmail.com").orElseThrow();
        String token = jwtUtil.generateToken(owner.getUserId(), owner.getEmail(), "owner");

        Room room = createTestPropertyAndRoom();

        RoomCreateRequest roomReq = new RoomCreateRequest();
        roomReq.setPropertyId(room.getProperty().getPropertyId());
        roomReq.setRoomNumber(room.getRoomNumber()); // Same number
        roomReq.setAreaSqm(new BigDecimal("25.5"));
        roomReq.setMaxCapacity(3);
        roomReq.setBasePrice(new BigDecimal("3500000"));
        roomReq.setWaterPriceM3(new BigDecimal("15000"));
        roomReq.setElecPriceKwh(new BigDecimal("3500"));
        roomReq.setElecKind(ElecKind.elec_normal);

        mockMvc.perform(post("/api/v1/rooms")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tên phòng đã tồn tại"));
    }
}
