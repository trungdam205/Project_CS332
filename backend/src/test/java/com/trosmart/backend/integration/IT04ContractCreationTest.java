package com.trosmart.backend.integration;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.entity.Contract;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.entity.RoomStatus;
import com.trosmart.backend.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class IT04ContractCreationTest extends BaseIntegrationTest {

    @Test
    public void testIT04_ContractCreationAndRoomStatusCascade() throws Exception {
        User owner = userRepository.findActiveByEmail("an.owner@gmail.com").orElseThrow();
        String token = jwtUtil.generateToken(owner.getUserId(), owner.getEmail(), "owner");

        User tenant = userRepository.findActiveByEmail("mai.tenant@gmail.com").orElseThrow();
        Room room = createTestPropertyAndRoom();

        ContractRequest req = new ContractRequest();
        req.setRoomId(room.getRoomId());
        req.setTenantId(tenant.getUserId());
        req.setStartDate(LocalDate.now());
        req.setEndDate(LocalDate.now().plusMonths(12));
        req.setDepositAmount(new BigDecimal("2000000"));
        req.setRentPricePerMonth(new BigDecimal("2500000"));

        String responseJson = mockMvc.perform(post("/api/contracts/create")
                        .header("Authorization", "Bearer " + token)
                        .param("ownerId", owner.getUserId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Contract contract = objectMapper.readValue(responseJson, Contract.class);
        assertEquals("pending", contract.getStatus());

        Room dbRoom = roomRepository.findById(room.getRoomId()).orElseThrow();
        assertEquals(RoomStatus.available, dbRoom.getStatus());
    }
}
