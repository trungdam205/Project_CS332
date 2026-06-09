package com.trosmart.backend.service;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.entity.Contract;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.entity.User;
import com.trosmart.backend.repository.ContractRepository;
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
}
