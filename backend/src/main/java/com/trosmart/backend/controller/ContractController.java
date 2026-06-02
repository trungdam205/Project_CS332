package com.trosmart.backend.controller;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.dto.request.SignatureRequest;
import com.trosmart.backend.entity.Contract;
import com.trosmart.backend.service.ContractService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contracts")
@RequiredArgsConstructor
public class ContractController {

    private final ContractService contractService;

    // 1. API Tạo hợp đồng nháp (Chủ nhà gọi khi chốt phòng với khách)
    // URL: POST http://localhost:8080/api/contracts/create?ownerId=1
    @PostMapping("/create")
    public ResponseEntity<Contract> createContract(
            @RequestBody ContractRequest request,
            @RequestParam Long ownerId) {
        Contract contract = contractService.createContract(request, ownerId);
        return ResponseEntity.ok(contract);
    }

    // 2. API Ký hợp đồng bằng OTP (Cả chủ nhà và khách đều dùng chung để xác thực)
    // URL: POST http://localhost:8080/api/contracts/sign
    @PostMapping("/sign")
    public ResponseEntity<String> signContract(@RequestBody SignatureRequest request) {
        String result = contractService.verifySignature(request.getContractId(), request.getOtpCode());
        return ResponseEntity.ok(result);
    }
}