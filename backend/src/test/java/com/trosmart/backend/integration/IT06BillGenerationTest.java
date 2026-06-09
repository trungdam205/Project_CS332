package com.trosmart.backend.integration;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.dto.response.BillResponse;
import com.trosmart.backend.entity.Contract;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class IT06BillGenerationTest extends BaseIntegrationTest {

    @Test
    public void testIT06_BillGenerationAndDepositInjection() throws Exception {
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

        Contract contract = contractService.createContract(req, owner.getUserId());
        contractService.verifySignature(contract.getContractId(), contract.getESignatureOtp());

        int month = LocalDate.now().getMonthValue();
        int year = LocalDate.now().getYear();

        String responseJson = mockMvc.perform(post("/api/bills/generate-from-record")
                        .header("Authorization", "Bearer " + token)
                        .param("roomId", room.getRoomId().toString())
                        .param("month", String.valueOf(month))
                        .param("year", String.valueOf(year))
                        .param("elecCurrent", "100")
                        .param("waterCurrent", "10")
                        .param("elecPrevious", "0")
                        .param("waterPrevious", "0"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        BillResponse billResp = objectMapper.readValue(responseJson, BillResponse.class);
        assertEquals("unpaid", billResp.getStatus());
        assertNotNull(billResp.getDepositAmount());
        assertEquals(0, new BigDecimal("2000000").compareTo(billResp.getDepositAmount()));
        
        // Total = Rent (2500000) + Elec (3500 * 100 = 350000) + Water (15000 * 10 = 150000) + Amenities (0) + Deposit (2000000)
        // Total = 2500000 + 350000 + 150000 + 0 + 2000000 = 5000000
        assertEquals(0, new BigDecimal("5000000").compareTo(billResp.getTotalAmount()));
    }
}
