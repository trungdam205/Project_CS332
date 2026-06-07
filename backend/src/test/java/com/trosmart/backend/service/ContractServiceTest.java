package com.trosmart.backend.service;

import com.trosmart.backend.dto.request.ContractRequest;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.entity.User;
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
}
