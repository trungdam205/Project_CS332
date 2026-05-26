package com.trosmart.backend.service;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.model.Contract;
import com.trosmart.backend.repository.ContractRepository;
import com.trosmart.backend.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractRepository contractRepository;
    private final PostRepository postRepository;

    // 1. Tạo hợp đồng nháp và sinh mã OTP hệ thống lưu vào e_signature_otp
    @Transactional
    public Contract createContract(ContractRequest request, Long ownerId) {
        String randomOtp = String.format("%06d", new SecureRandom().nextInt(999999));

        Contract contract = Contract.builder()
                .roomId(request.getRoomId())
                .ownerId(ownerId)
                .tenantId(request.getTenantId())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .depositAmount(request.getDepositAmount())
                .rentPricePerMonth(request.getRentPricePerMonth())
                .eSignatureOtp(randomOtp) // Lưu mã OTP trực tiếp vào hợp đồng theo sơ đồ mới
                .status("pending")
                .build();

        System.out.println("=== TEST OTP FOR CONTRACT SIGNING IS: " + randomOtp);
        return contractRepository.save(contract);
    }

    // 2. Xác thực OTP ký kết (Kích hoạt hợp đồng + Tự động ẩn bài đăng phòng đó)
    @Transactional
    public String verifySignature(Long contractId, String otpCode) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hợp đồng!"));

        if ("active".equals(contract.getStatus())) {
            return "Hợp đồng này đã được ký và kích hoạt trước đó!";
        }

        if (!contract.getESignatureOtp().equals(otpCode)) {
            throw new RuntimeException("Mã OTP ký kết không chính xác!");
        }

        // Cập nhật trạng thái hợp đồng thành active
        contract.setStatus("active");
        contract.setSignedAt(LocalDateTime.now());
        contractRepository.save(contract);

        // TỰ ĐỘNG HÓA: Ẩn ngay bài viết tìm người thuê của phòng này (UR-L02 / FR-02)
        postRepository.hidePostByRoomId(contract.getRoomId());

        return "Ký hợp đồng thành công! Phòng đã được thuê, tin đăng tìm phòng đã tự động ẩn.";
    }
}