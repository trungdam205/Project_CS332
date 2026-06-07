package com.trosmart.backend.repository;

import com.trosmart.backend.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findAllByProperty_PropertyId(Long propertyId);

    java.util.Optional<Room> findByProperty_PropertyIdAndRoomNumberAndDeletedAtIsNull(Long propertyId, String roomNumber);

    // Thêm hàm search nâng cao kết hợp JOIN sang bảng Property
    @Query("SELECT r FROM Room r " +
            "JOIN r.property p " +
            "WHERE (:district IS NULL OR p.district LIKE %:district%) " +
            "AND (:ward IS NULL OR p.ward LIKE %:ward%) " +
            "AND (:street IS NULL OR p.street LIKE %:street%) " +
            "AND (:minPrice IS NULL OR r.basePrice >= :minPrice) " +
            "AND (:maxPrice IS NULL OR r.basePrice <= :maxPrice) " +
            "AND (:status IS NULL OR r.status = :status) " +
            "AND (:type IS NULL OR p.type = :type) " +
            "AND (:amenityCount = 0L OR (SELECT COUNT(ra) FROM RoomAmenity ra WHERE ra.room = r AND ra.amenity.amenityId IN :amenityIds) = :amenityCount) " +
            "AND r.deletedAt IS NULL")
    List<Room> searchRooms(
            @Param("district") String district,
            @Param("ward") String ward,
            @Param("street") String street,
            @Param("minPrice") Long minPrice,
            @Param("maxPrice") Long maxPrice,
            @Param("status") com.trosmart.backend.entity.RoomStatus status,
            @Param("type") String type,
            @Param("amenityIds") List<Long> amenityIds,
            @Param("amenityCount") Long amenityCount
    );
}