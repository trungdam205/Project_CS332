package com.trosmart.backend.service;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.entity.Contract;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.entity.User;
import com.trosmart.backend.repository.ContractRepository;
import com.trosmart.backend.repository.NotificationRepository;
import com.trosmart.backend.repository.RoomRepository;
import com.trosmart.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class ContractServiceTest {

    @Autowired
    private ContractService contractService;

    @Autowired
    private ContractRepository contractRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    public void testCreateContractOnUnavailableRoomThrowsException() {
        // Fetch existing room and user
        List<Room> rooms = roomRepository.findAll();
        assertFalse(rooms.isEmpty(), "Rooms list should not be empty");
        Room room = rooms.get(0);

        List<User> users = userRepository.findAll();
        assertFalse(users.isEmpty(), "Users list should not be empty");
        User user = users.get(0);

        // Update the room's status to 'unavailable'
        jdbcTemplate.update("UPDATE `room` SET status = 'unavailable' WHERE room_id = ?", room.getRoomId());

        // Prepare the contract request payload
        ContractRequest request = new ContractRequest();
        request.setRoomId(room.getRoomId());
        request.setTenantId(user.getUserId());
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusMonths(6));
        request.setDepositAmount(new BigDecimal("1000000"));
        request.setRentPricePerMonth(room.getBasePrice());

        // Verify that contract creation throws RuntimeException due to room status
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            contractService.createContract(request, 1L); // ownerId can be any ID (e.g. 1L)
        });

        assertTrue(exception.getMessage().contains("Phòng này đã được cho thuê") || exception.getMessage().contains("unavailable"),
                "Exception message should mention room is rented or unavailable");
    }

    @Test
    public void testSignContractWithWrongOTPFails() {
        // Fetch existing room and user
        List<Room> rooms = roomRepository.findAll();
        assertFalse(rooms.isEmpty(), "Rooms list should not be empty");
        Room room = rooms.get(0);

        // Ensure room is available
        jdbcTemplate.update("UPDATE `room` SET status = 'available' WHERE room_id = ?", room.getRoomId());

        List<User> users = userRepository.findAll();
        assertFalse(users.isEmpty(), "Users list should not be empty");
        User user = users.get(0);

        // Prepare the contract request payload
        ContractRequest request = new ContractRequest();
        request.setRoomId(room.getRoomId());
        request.setTenantId(user.getUserId());
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusMonths(6));
        request.setDepositAmount(new BigDecimal("1000000"));
        request.setRentPricePerMonth(room.getBasePrice());

        // Create the draft contract (status will be 'pending')
        Contract contract = contractService.createContract(request, 1L); // ownerId can be any ID (e.g. 1L)
        assertNotNull(contract);
        assertEquals("pending", contract.getStatus());
        assertNotNull(contract.getESignatureOtp());

        // Attempt to verify/sign contract with an incorrect OTP
        String wrongOtp = "WRONG_OTP";
        assertNotEquals(contract.getESignatureOtp(), wrongOtp);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            contractService.verifySignature(contract.getContractId(), wrongOtp);
        });

        assertEquals("Mã OTP ký kết không chính xác!", exception.getMessage());

        // Verify that contract status remains 'pending'
        Contract fetchedContract = contractRepository.findById(contract.getContractId()).orElseThrow();
        assertEquals("pending", fetchedContract.getStatus(), "Contract status should remain pending after signature failure");
    }

    @Test
    public void testOTPBoundaryAllZeros() {
        // Fetch existing room and user
        List<Room> rooms = roomRepository.findAll();
        assertFalse(rooms.isEmpty(), "Rooms list should not be empty");
        Room room = rooms.get(0);

        // Ensure room is available
        jdbcTemplate.update("UPDATE `room` SET status = 'available' WHERE room_id = ?", room.getRoomId());

        List<User> users = userRepository.findAll();
        assertFalse(users.isEmpty(), "Users list should not be empty");
        User user = users.get(0);

        // Prepare the contract request payload
        ContractRequest request = new ContractRequest();
        request.setRoomId(room.getRoomId());
        request.setTenantId(user.getUserId());
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusMonths(6));
        request.setDepositAmount(new BigDecimal("1000000"));
        request.setRentPricePerMonth(room.getBasePrice());

        // Create the draft contract
        Contract contract = contractService.createContract(request, 1L);
        assertNotNull(contract);

        // Force set the stored OTP to "000000"
        contract.setESignatureOtp("000000");
        contractRepository.saveAndFlush(contract);

        // 1. Verify that matching signature with "000000" succeeds
        String result = contractService.verifySignature(contract.getContractId(), "000000");
        assertTrue(result.contains("thành công") || result.contains("kích hoạt"));

        // 2. Re-create another contract to check mismatch with "000000"
        jdbcTemplate.update("UPDATE `room` SET status = 'available' WHERE room_id = ?", room.getRoomId());
        Contract contract2 = contractService.createContract(request, 1L);
        assertNotNull(contract2);

        // Ensure its OTP is not "000000"
        contract2.setESignatureOtp("123456");
        contractRepository.saveAndFlush(contract2);

        // Signature with "000000" should now fail as it mismatches
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            contractService.verifySignature(contract2.getContractId(), "000000");
        });
        assertEquals("Mã OTP ký kết không chính xác!", exception.getMessage());
    }

    @Test
    public void testSignContractWithCorrectOTP() {
        // EP-OTP-01: Correct OTP
        List<Room> rooms = roomRepository.findAll();
        assertFalse(rooms.isEmpty(), "Rooms list should not be empty");
        Room room = rooms.get(0);

        // Ensure room is available
        jdbcTemplate.update("UPDATE `room` SET status = 'available' WHERE room_id = ?", room.getRoomId());

        List<User> users = userRepository.findAll();
        assertFalse(users.isEmpty(), "Users list should not be empty");
        User user = users.get(0);

        // Prepare request
        ContractRequest request = new ContractRequest();
        request.setRoomId(room.getRoomId());
        request.setTenantId(user.getUserId());
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusMonths(6));
        request.setDepositAmount(new BigDecimal("1000000"));
        request.setRentPricePerMonth(room.getBasePrice());

        // Create draft contract
        Contract contract = contractService.createContract(request, 1L);
        assertNotNull(contract);
        assertEquals("pending", contract.getStatus());

        // Sign contract with correct OTP
        String result = contractService.verifySignature(contract.getContractId(), contract.getESignatureOtp());
        assertTrue(result.contains("thành công") || result.contains("kích hoạt"));

        // Verify contract status is now 'active'
        Contract signedContract = contractRepository.findById(contract.getContractId()).orElseThrow();
        assertEquals("active", signedContract.getStatus());

        // Verify room status in DB is now 'unavailable' (which represents occupied/rented)
        String roomStatus = jdbcTemplate.queryForObject("SELECT status FROM `room` WHERE room_id = ?", String.class, room.getRoomId());
        assertEquals("unavailable", roomStatus);
    }

    @Test
    public void testSignContractWithExpiredOTP() {
        // EP-OTP-03: Expired OTP
        List<Room> rooms = roomRepository.findAll();
        assertFalse(rooms.isEmpty(), "Rooms list should not be empty");
        Room room = rooms.get(0);

        // Ensure room is available
        jdbcTemplate.update("UPDATE `room` SET status = 'available' WHERE room_id = ?", room.getRoomId());

        List<User> users = userRepository.findAll();
        assertFalse(users.isEmpty(), "Users list should not be empty");
        User user = users.get(0);

        // Prepare request
        ContractRequest request = new ContractRequest();
        request.setRoomId(room.getRoomId());
        request.setTenantId(user.getUserId());
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusMonths(6));
        request.setDepositAmount(new BigDecimal("1000000"));
        request.setRentPricePerMonth(room.getBasePrice());

        // Create draft contract
        Contract contract = contractService.createContract(request, 1L);
        assertNotNull(contract);

        // Force contract's createdAt to 10 minutes ago to simulate expiration
        contract.setCreatedAt(java.time.LocalDateTime.now().minusMinutes(10));
        contractRepository.saveAndFlush(contract);

        // Attempt to verify signature with the correct OTP, but it should fail because it has expired
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            contractService.verifySignature(contract.getContractId(), contract.getESignatureOtp());
        });

        assertEquals("Mã OTP đã hết hạn!", exception.getMessage());

        // Verify contract status remains 'pending'
        Contract fetchedContract = contractRepository.findById(contract.getContractId()).orElseThrow();
        assertEquals("pending", fetchedContract.getStatus());
    }

    // ══════════════════════════════════════════════════════════
    // EP-EXPIRY-01: Hợp đồng còn ≤ 7 ngày → phải có notification
    // ══════════════════════════════════════════════════════════
    @Test
    public void testContractExpiryNotification_TriggersWhenWithin7Days() {
        // Lấy room và user có sẵn
        List<Room> rooms = roomRepository.findAll();
        assertFalse(rooms.isEmpty(), "Rooms list should not be empty");
        Room room = rooms.get(0);
        jdbcTemplate.update("UPDATE `room` SET status = 'available' WHERE room_id = ?", room.getRoomId());

        List<User> users = userRepository.findAll();
        assertFalse(users.isEmpty(), "Users list should not be empty");
        User user = users.get(0);

        // Tạo hợp đồng với endDate = hôm nay + 3 ngày (nằm trong ngưỡng 7 ngày)
        ContractRequest request = new ContractRequest();
        request.setRoomId(room.getRoomId());
        request.setTenantId(user.getUserId());
        request.setStartDate(LocalDate.now().minusMonths(6));
        request.setEndDate(LocalDate.now().plusDays(3));
        request.setDepositAmount(new BigDecimal("1000000"));
        request.setRentPricePerMonth(room.getBasePrice());

        Contract contract = contractService.createContract(request, 1L);
        assertNotNull(contract);

        // Ký hợp đồng để trạng thái = "active"
        String result = contractService.verifySignature(contract.getContractId(), contract.getESignatureOtp());
        assertTrue(result.contains("thành công") || result.contains("kích hoạt"));

        // Đếm notification trước khi check
        long beforeCount = notificationRepository.count();

        // Gọi method kiểm tra hợp đồng sắp hết hạn
        int notified = contractService.checkAndPushContractExpiryNotifications();

        // Phải có ít nhất 1 hợp đồng được thông báo
        assertTrue(notified >= 1, "Phải có ít nhất 1 hợp đồng sắp hết hạn được push notification");

        // Phải có notification mới được tạo
        long afterCount = notificationRepository.count();
        assertTrue(afterCount > beforeCount, "Phải có notification mới được tạo");

        // Kiểm tra loại notification là contract_expiry
        notificationRepository.findAll().stream()
                .filter(n -> n.getRefId() != null && n.getRefId().equals(contract.getContractId()))
                .forEach(n -> assertEquals("contract_expiry", n.getType().name(),
                        "Notification type phải là contract_expiry"));
    }

    // ══════════════════════════════════════════════════════════
    // EP-EXPIRY-02: Hợp đồng còn > 7 ngày → KHÔNG trigger notification
    // ══════════════════════════════════════════════════════════
    @Test
    public void testContractExpiryNotification_DoesNotTriggerWhenOver7Days() {
        List<Room> rooms = roomRepository.findAll();
        assertFalse(rooms.isEmpty());
        Room room = rooms.get(0);
        jdbcTemplate.update("UPDATE `room` SET status = 'available' WHERE room_id = ?", room.getRoomId());

        List<User> users = userRepository.findAll();
        assertFalse(users.isEmpty());
        User user = users.get(0);

        // endDate = hôm nay + 30 ngày (ngoài ngưỡng 7 ngày)
        ContractRequest request = new ContractRequest();
        request.setRoomId(room.getRoomId());
        request.setTenantId(user.getUserId());
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusDays(30));
        request.setDepositAmount(new BigDecimal("1000000"));
        request.setRentPricePerMonth(room.getBasePrice());

        Contract contract = contractService.createContract(request, 1L);
        contractService.verifySignature(contract.getContractId(), contract.getESignatureOtp());

        long beforeCount = notificationRepository.count();

        // Gọi check — hợp đồng endDate+30 ngày sẽ không nằm trong khoảng [today, today+7]
        contractService.checkAndPushContractExpiryNotifications();

        long afterCount = notificationRepository.count();

        // Số notification phải KHÔNG tăng cho hợp đồng này
        boolean noNewExpiryForThisContract = notificationRepository.findAll().stream()
                .filter(n -> n.getRefId() != null && n.getRefId().equals(contract.getContractId()))
                .noneMatch(n -> "contract_expiry".equals(n.getType().name()));
        assertTrue(noNewExpiryForThisContract,
                "Hợp đồng còn 30 ngày KHÔNG được tạo notification contract_expiry");
    }

    // ══════════════════════════════════════════════════════════
    // EP-EXPIRY-03: Hợp đồng đã terminated → KHÔNG trigger notification
    // ══════════════════════════════════════════════════════════
    @Test
    public void testContractExpiryNotification_DoesNotTriggerForTerminatedContract() {
        List<Room> rooms = roomRepository.findAll();
        assertFalse(rooms.isEmpty());
        Room room = rooms.get(0);
        jdbcTemplate.update("UPDATE `room` SET status = 'available' WHERE room_id = ?", room.getRoomId());

        List<User> users = userRepository.findAll();
        assertFalse(users.isEmpty());
        User user = users.get(0);

        // Tạo hợp đồng sắp hết hạn (còn 3 ngày) nhưng sẽ terminate trước khi check
        ContractRequest request = new ContractRequest();
        request.setRoomId(room.getRoomId());
        request.setTenantId(user.getUserId());
        request.setStartDate(LocalDate.now().minusMonths(6));
        request.setEndDate(LocalDate.now().plusDays(3));
        request.setDepositAmount(new BigDecimal("1000000"));
        request.setRentPricePerMonth(room.getBasePrice());

        Contract contract = contractService.createContract(request, 1L);
        contractService.verifySignature(contract.getContractId(), contract.getESignatureOtp());

        // Terminate hợp đồng — status trở thành "terminated"
        contractService.terminateContract(contract.getContractId());

        // Xác nhận trạng thái đã là terminated
        Contract terminated = contractRepository.findById(contract.getContractId()).orElseThrow();
        assertEquals("terminated", terminated.getStatus());

        // Gọi check — hợp đồng terminated KHÔNG nằm trong query (chỉ lấy status = 'active')
        contractService.checkAndPushContractExpiryNotifications();

        // Không được có notification contract_expiry cho hợp đồng này
        boolean noExpiryNotification = notificationRepository.findAll().stream()
                .filter(n -> n.getRefId() != null && n.getRefId().equals(contract.getContractId()))
                .noneMatch(n -> "contract_expiry".equals(n.getType().name()));
        assertTrue(noExpiryNotification,
                "Hợp đồng đã terminated KHÔNG được tạo notification contract_expiry");
    }
}
