package com.trosmart.backend.service;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.entity.Contract;
import com.trosmart.backend.entity.User;
import com.trosmart.backend.repository.ContractRepository;
import com.trosmart.backend.repository.PostRepository;
import com.trosmart.backend.repository.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractRepository contractRepository;
    private final PostRepository postRepository;
    private final JdbcTemplate jdbcTemplate;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    // 1. Tạo hợp đồng nháp và sinh mã OTP hệ thống lưu vào e_signature_otp
    @Transactional
    public Contract createContract(ContractRequest request, Long ownerId) {
        // Validate that referenced Room and Tenant exist to avoid DB FK exception
        Long roomId = request.getRoomId();
        Long tenantId = request.getTenantId();

        Integer roomExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM `room` WHERE room_id = ?", Integer.class, roomId);
        if (roomExists == null || roomExists == 0) {
            throw new RuntimeException("Phòng (room_id=" + roomId + ") không tồn tại. Vui lòng kiểm tra roomId trong request.");
        }

        String roomStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM `room` WHERE room_id = ?", String.class, roomId);
        if ("unavailable".equalsIgnoreCase(roomStatus)) {
            throw new RuntimeException("Phòng này đã được cho thuê (trạng thái: unavailable) và không thể tạo thêm hợp đồng mới!");
        }

        Integer tenantExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM `user` WHERE user_id = ?", Integer.class, tenantId);
        if (tenantExists == null || tenantExists == 0) {
            throw new RuntimeException("Người thuê (tenantId=" + tenantId + ") không tồn tại. Vui lòng kiểm tra tenantId trong request.");
        }

        String randomOtp = String.format("%06d", new SecureRandom().nextInt(999999));

        Contract contract = Contract.builder()
                .roomId(request.getRoomId())
                .ownerId(ownerId)
                .tenantId(request.getTenantId())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .depositAmount(request.getDepositAmount())
                .eSignatureOtp(randomOtp) // Lưu mã OTP trực tiếp vào hợp đồng theo sơ đồ mới
                .status("pending")
                .createdAt(LocalDateTime.now()) // <-- THÊM DÒNG NÀY ĐỂ ĐỒNG BỘ THỜI GIAN TẠO
                .updatedAt(LocalDateTime.now()) // <-- THÊM DÒNG NÀY ĐỂ FIX TRIỆT ĐỂ LỖI Column 'updated_at' cannot be null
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

        if (contract.getCreatedAt() != null && contract.getCreatedAt().plusMinutes(5).isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Mã OTP đã hết hạn!");
        }

        if (!contract.getESignatureOtp().equals(otpCode)) {
            throw new RuntimeException("Mã OTP ký kết không chính xác!");
        }

        // Kiểm tra xem phòng này đã có hợp đồng nào hoạt động chưa để chặn ký trùng
        java.util.List<Contract> activeContractsForRoom = contractRepository.findByRoomIdAndStatus(contract.getRoomId(), "active");
        if (!activeContractsForRoom.isEmpty()) {
            throw new RuntimeException("Phòng này đã có hợp đồng thuê khác đang hoạt động! Không thể ký thêm hợp đồng.");
        }

        // Cập nhật trạng thái hợp đồng thành active
        contract.setStatus("active");
        contract.setSignedAt(LocalDateTime.now());
        contract.setUpdatedAt(LocalDateTime.now()); // <-- NÊN CẬP NHẬT CẢ Ở ĐÂY KHI THAY ĐỔI TRẠNG THÁI HỢP ĐỒNG
        contractRepository.save(contract);

        // TỰ ĐỘNG HÓA: Ẩn ngay bài viết tìm người thuê của phòng này (UR-L02 / FR-02)
        postRepository.hidePostByRoomId(contract.getRoomId());

        // Cập nhật trạng thái phòng thành 'unavailable' (Đã thuê)
        jdbcTemplate.update("UPDATE `room` SET status = 'unavailable' WHERE room_id = ?", contract.getRoomId());

        return "Ký hợp đồng thành công! Phòng đã được thuê";
    }

    // 3. Lấy hợp đồng đang hoạt động hoặc đang chờ ký (pending) của Khách thuê
    public Contract getActiveContractByTenantId(Long tenantId) {
        java.util.List<Contract> contracts = contractRepository.findByTenantId(tenantId);
        // 1. Ưu tiên hợp đồng đã ký (active)
        Contract active = contracts.stream()
                .filter(c -> "active".equals(c.getStatus()))
                .findFirst()
                .orElse(null);
        if (active != null) return active;

        // 2. Trả về hợp đồng đang chờ ký (pending) nếu chưa ký hợp đồng nào
        return contracts.stream()
                .filter(c -> "pending".equals(c.getStatus()))
                .findFirst()
                .orElse(null);
    }

    // 4. Lấy hợp đồng đang hoạt động của phòng trọ
    public Contract getActiveContractByRoomId(Long roomId) {
        java.util.List<Contract> contracts = contractRepository.findByRoomIdAndStatus(roomId, "active");
        if (contracts.isEmpty()) {
            return null;
        }
        return contracts.get(0);
    }

    // 5. Xóa hợp đồng nháp
    @Transactional
    public void deleteContract(Long contractId) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hợp đồng!"));
        if (!"pending".equals(contract.getStatus())) {
            throw new RuntimeException("Chỉ có thể xóa hợp đồng ở trạng thái chờ ký!");
        }
        contractRepository.delete(contract);
    }

    // 6. Sinh lại mã OTP cho hợp đồng nháp
    @Transactional
    public Contract regenerateOtp(Long contractId) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hợp đồng!"));
        if (!"pending".equals(contract.getStatus())) {
            throw new RuntimeException("Chỉ có thể sinh lại mã OTP cho hợp đồng đang chờ ký!");
        }
        String randomOtp = String.format("%06d", new SecureRandom().nextInt(999999));
        contract.setESignatureOtp(randomOtp);
        contract.setUpdatedAt(LocalDateTime.now());
        return contractRepository.save(contract);
    }

    // 7. Lấy danh sách hợp đồng chờ ký của chủ nhà
    public java.util.List<Contract> getPendingContractsByOwnerId(Long ownerId) {
        return contractRepository.findByOwnerIdAndStatus(ownerId, "pending");
    }

    // 8. Lấy danh sách hợp đồng chờ ký của khách thuê
    public java.util.List<Contract> getPendingContractsByTenantId(Long tenantId) {
        return contractRepository.findByTenantIdAndStatus(tenantId, "pending");
    }

    // 9. Lấy danh sách hợp đồng hoạt động (active) của khách thuê
    public java.util.List<Contract> getActiveContractsByTenantId(Long tenantId) {
        return contractRepository.findByTenantIdAndStatus(tenantId, "active");
    }

    // 10. Kết thúc hợp đồng (Chuyển trạng thái sang terminated và cập nhật phòng thành available)
    @Transactional
    public Contract terminateContract(Long contractId) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hợp đồng!"));
        if (!"active".equals(contract.getStatus())) {
            throw new RuntimeException("Chỉ có thể kết thúc hợp đồng đang hoạt động!");
        }
        contract.setStatus("terminated");
        contract.setUpdatedAt(LocalDateTime.now());
        
        // Cập nhật trạng thái phòng thành 'available' (Trống) chỉ khi không còn hợp đồng active nào khác cho phòng này
        java.util.List<Contract> activeContractsForRoom = contractRepository.findByRoomIdAndStatus(contract.getRoomId(), "active");
        activeContractsForRoom.removeIf(c -> c.getContractId().equals(contractId));
        if (activeContractsForRoom.isEmpty()) {
            jdbcTemplate.update("UPDATE `room` SET status = 'available' WHERE room_id = ?", contract.getRoomId());
        }
        
        return contractRepository.save(contract);
    }

    // 11. Kiểm tra hợp đồng sắp hết hạn (≤ 7 ngày) và push notification
    @Transactional
    public int checkAndPushContractExpiryNotifications() {
        LocalDate today = LocalDate.now();
        LocalDate threshold = today.plusDays(7);

        // Lấy tất cả hợp đồng active có endDate trong khoảng (today, today+7]
        List<Contract> expiringContracts = contractRepository
                .findByStatusAndEndDateBetween("active", today, threshold);

        int count = 0;
        for (Contract contract : expiringContracts) {
            long daysLeft = ChronoUnit.DAYS.between(today, contract.getEndDate());
            String roomNumber = jdbcTemplate.queryForObject(
                    "SELECT room_number FROM `room` WHERE room_id = ?",
                    String.class, contract.getRoomId());

            // Push cho tenant
            userRepository.findById(contract.getTenantId()).ifPresent(tenant ->
                    notificationService.pushContractExpiry(tenant, contract.getContractId(), roomNumber)
            );

            // Push cho owner
            userRepository.findById(contract.getOwnerId()).ifPresent(owner ->
                    notificationService.pushContractExpiry(owner, contract.getContractId(), roomNumber)
            );

            count++;
        }
        return count;
    }
}