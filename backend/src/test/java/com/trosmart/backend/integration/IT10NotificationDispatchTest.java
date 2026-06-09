package com.trosmart.backend.integration;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.entity.Contract;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class IT10NotificationDispatchTest extends BaseIntegrationTest {

    @Test
    public void testIT10_NotificationDispatchOnNewBill() throws Exception {
        User owner = userRepository.findActiveByEmail("an.owner@gmail.com").orElseThrow();
        String token = jwtUtil.generateToken(owner.getUserId(), owner.getEmail(), "owner");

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

        mockMvc.perform(post("/api/bills/generate-from-record")
                        .header("Authorization", "Bearer " + token)
                        .param("roomId", room.getRoomId().toString())
                        .param("month", String.valueOf(month))
                        .param("year", String.valueOf(year))
                        .param("elecCurrent", "100")
                        .param("waterCurrent", "10")
                        .param("elecPrevious", "0")
                        .param("waterPrevious", "0"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].type").value("bill_due"));
    }
}
