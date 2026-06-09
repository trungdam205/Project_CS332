package com.trosmart.backend.integration;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.dto.request.SignatureRequest;
import com.trosmart.backend.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class IT05OtpContractSigningTest extends BaseIntegrationTest {

    @Test
    public void testIT05_OtpContractSigningAndRoomStatusUpdate() throws Exception {
        User owner = userRepository.findActiveByEmail("an.owner@gmail.com").orElseThrow();
        String token = jwtUtil.generateToken(owner.getUserId(), owner.getEmail(), "owner");

        User tenant = userRepository.findActiveByEmail("mai.tenant@gmail.com").orElseThrow();
        Room room = createTestPropertyAndRoom();

        Post post = new Post();
        post.setRoomId(room.getRoomId());
        post.setTitle("Phòng trọ Test");
        post.setDescription("Mô tả test");
        post.setStatus("active");
        post.setUpdatedAt(LocalDateTime.now()); // Set explicitly to satisfy DB NOT NULL constraint
        postRepository.save(post);

        ContractRequest req = new ContractRequest();
        req.setRoomId(room.getRoomId());
        req.setTenantId(tenant.getUserId());
        req.setStartDate(LocalDate.now());
        req.setEndDate(LocalDate.now().plusMonths(12));
        req.setDepositAmount(new BigDecimal("2000000"));
        req.setRentPricePerMonth(new BigDecimal("2500000"));

        Contract contract = contractService.createContract(req, owner.getUserId());
        assertNotNull(contract.getESignatureOtp());

        SignatureRequest sigReq = new SignatureRequest();
        sigReq.setContractId(contract.getContractId());
        sigReq.setOtpCode(contract.getESignatureOtp());

        mockMvc.perform(post("/api/contracts/sign")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sigReq)))
                .andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        Contract signedContract = contractRepository.findById(contract.getContractId()).orElseThrow();
        assertEquals("active", signedContract.getStatus());

        Room dbRoom = roomRepository.findById(room.getRoomId()).orElseThrow();
        assertEquals(RoomStatus.unavailable, dbRoom.getStatus());

        Post updatedPost = postRepository.findById(post.getPostId()).orElseThrow();
        assertEquals("hidden", updatedPost.getStatus());
    }
}
