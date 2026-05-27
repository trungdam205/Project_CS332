package com.trosmart.backend.repository;

import com.trosmart.backend.entity.RoomAmenity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RoomAmenityRepository extends JpaRepository<RoomAmenity, Long> {

    void deleteAllByRoom_RoomId(Long roomId);
    List<RoomAmenity> findByRoomRoomId(Long roomId);
}