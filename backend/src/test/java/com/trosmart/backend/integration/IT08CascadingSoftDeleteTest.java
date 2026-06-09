package com.trosmart.backend.integration;

import com.trosmart.backend.entity.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class IT08CascadingSoftDeleteTest extends BaseIntegrationTest {

    @Test
    public void testIT08_CascadingSoftDeleteOfProperty() throws Exception {
        User owner = userRepository.findActiveByEmail("an.owner@gmail.com").orElseThrow();
        String token = jwtUtil.generateToken(owner.getUserId(), owner.getEmail(), "owner");

        // Create Property dynamically
        Property property = new Property();
        property.setOwnerId(owner.getUserId());
        property.setName("Prop to Delete");
        property.setStreet("Street");
        property.setWard("Ward");
        property.setDistrict("District");
        property.setCity("City");
        property.setType(PropertyType.house);
        property = propertyRepository.save(property);

        // Create Room dynamically
        Room room = new Room();
        room.setProperty(property);
        room.setRoomNumber("ROOM-DEL");
        room.setAreaSqm(new BigDecimal("20.0"));
        room.setMaxCapacity(2);
        room.setBasePrice(new BigDecimal("2500000"));
        room.setElecPriceKwh(new BigDecimal("3500"));
        room.setWaterPriceM3(new BigDecimal("15000"));
        room.setElecKind(ElecKind.elec_normal);
        room.setStatus(RoomStatus.available);
        room.setUpdatedAt(LocalDateTime.now());
        room = roomRepository.save(room);

        // Create Post dynamically
        Post post = new Post();
        post.setRoomId(room.getRoomId());
        post.setTitle("Post to Hide");
        post.setDescription("Description");
        post.setStatus("active");
        post.setUpdatedAt(LocalDateTime.now());
        post = postRepository.save(post);

        mockMvc.perform(delete("/api/v1/properties/" + property.getPropertyId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();

        Property dbProperty = propertyRepository.findById(property.getPropertyId()).orElseThrow();
        assertNotNull(dbProperty.getDeletedAt());

        Room dbRoom = roomRepository.findById(room.getRoomId()).orElseThrow();
        assertNotNull(dbRoom.getDeletedAt());

        Post dbPost = postRepository.findById(post.getPostId()).orElseThrow();
        assertEquals("hidden", dbPost.getStatus());
    }
}
