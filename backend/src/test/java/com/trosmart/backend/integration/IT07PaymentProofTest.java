package com.trosmart.backend.integration;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.dto.response.ApiResponse;
import com.trosmart.backend.entity.Contract;
import com.trosmart.backend.entity.MonthlyBill;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class IT07PaymentProofTest extends BaseIntegrationTest {

    @Test
    public void testIT07_PaymentProofSubmissionAndApproval() throws Exception {
        User owner = userRepository.findActiveByEmail("an.owner@gmail.com").orElseThrow();
        String ownerToken = jwtUtil.generateToken(owner.getUserId(), owner.getEmail(), "owner");

        User tenant = userRepository.findActiveByEmail("mai.tenant@gmail.com").orElseThrow();
        String tenantToken = jwtUtil.generateToken(tenant.getUserId(), tenant.getEmail(), "tenant");

        Room room = createTestPropertyAndRoom();

        ContractRequest req = new ContractRequest();
        req.setRoomId(room.getRoomId());
        req.setTenantId(tenant.getUserId());
        req.setStartDate(LocalDate.now());
        req.setEndDate(LocalDate.now().plusMonths(12));
        req.setDepositAmount(new BigDecimal("2000000"));
        req.setRentPricePerMonth(new BigDecimal("2500000"));

        Contract contract = contractService.createContract(req, owner.getUserId());
        contractService.verifySignature(contract.getContractId(), contract.getESignatureOtp());

        int month = LocalDate.now().getMonthValue();
        int year = LocalDate.now().getYear();
        MonthlyBill bill = billService.generateBillFromRecord(room.getRoomId(), month, year, new BigDecimal("100"), new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ZERO, null);

        MockMultipartFile mockFile = new MockMultipartFile("file", "receipt.png", "image/png", "mock-image-data".getBytes());

        String uploadJson = mockMvc.perform(multipart("/api/bills/upload-proof")
                        .file(mockFile)
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        ApiResponse<String> apiResponse = objectMapper.readValue(uploadJson, new com.fasterxml.jackson.core.type.TypeReference<ApiResponse<String>>() {});
        String proofUrl = apiResponse.getData();
        assertNotNull(proofUrl);

        mockMvc.perform(put("/api/bills/" + bill.getBillId() + "/status")
                        .header("Authorization", "Bearer " + tenantToken)
                        .param("status", "pending_approval")
                        .param("paymentProofUrl", proofUrl))
                .andExpect(status().isOk());

        MonthlyBill updatedBill = monthlyBillRepository.findById(bill.getBillId()).orElseThrow();
        assertEquals("pending_confirm", updatedBill.getStatus());
        assertEquals(proofUrl, updatedBill.getPaymentProofUrl());

        mockMvc.perform(put("/api/bills/" + bill.getBillId() + "/status")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("status", "paid"))
                .andExpect(status().isOk());

        MonthlyBill approvedBill = monthlyBillRepository.findById(bill.getBillId()).orElseThrow();
        assertEquals("paid", approvedBill.getStatus());
        assertNotNull(approvedBill.getPaidAt());
        assertEquals(proofUrl, approvedBill.getPaymentProofUrl());
    }
}
