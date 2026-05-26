package com.trosmart.backend.service.impl;

import com.trosmart.backend.dto.request.RoomAmenityRequest;
import com.trosmart.backend.dto.request.RoomCreateRequest;
import com.trosmart.backend.dto.request.RoomUpdateRequest;
import com.trosmart.backend.dto.response.RoomResponse;
import com.trosmart.backend.entity.*;
import com.trosmart.backend.repository.AmenityRepository;
import com.trosmart.backend.repository.PropertyRepository;
import com.trosmart.backend.repository.RoomAmenityRepository;
import com.trosmart.backend.repository.RoomRepository;
import com.trosmart.backend.service.RoomService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final PropertyRepository propertyRepository;
    private final AmenityRepository amenityRepository;
    private final RoomAmenityRepository roomAmenityRepository;

    public RoomServiceImpl(RoomRepository roomRepository, PropertyRepository propertyRepository,
                           AmenityRepository amenityRepository, RoomAmenityRepository roomAmenityRepository) {
        this.roomRepository = roomRepository;
        this.propertyRepository = propertyRepository;
        this.amenityRepository = amenityRepository;
        this.roomAmenityRepository = roomAmenityRepository;
    }

    @Override
    public List<RoomResponse> searchRooms(String district, Long minPrice, Long maxPrice, String status, String type) {
        List<Room> allRooms = roomRepository.findAll();

        return allRooms.stream()
                .filter(room -> status == null || room.getStatus().name().equalsIgnoreCase(status))
                .filter(room -> minPrice == null || room.getBasePrice().longValue() >= minPrice)
                .filter(room -> maxPrice == null || room.getBasePrice().longValue() <= maxPrice)
                .filter(room -> district == null || room.getProperty().getDistrict().toLowerCase().contains(district.toLowerCase()))
                .filter(room -> type == null || (room.getProperty() != null && room.getProperty().getType().toString().toLowerCase().contains(type.toLowerCase())))                .map(RoomResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<RoomResponse> getRoomsByPropertyId(Long propertyId) {
        return roomRepository.findAllByProperty_PropertyId(propertyId).stream()
                .map(RoomResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public RoomResponse getRoomById(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng với ID: " + id));
        return RoomResponse.fromEntity(room);
    }

    @Override
    @Transactional
    public RoomResponse createRoom(RoomCreateRequest request) {
        Property property = propertyRepository.findById(request.getPropertyId())
                .orElseThrow(() -> new RuntimeException("Khu trọ không tồn tại!"));

        Room room = new Room();
        room.setProperty(property);
        room.setRoomNumber(request.getRoomNumber());
        room.setAreaSqm(request.getAreaSqm());
        room.setMaxCapacity(request.getMaxCapacity());
        room.setBasePrice(request.getBasePrice());
        room.setElecPriceKwh(request.getElecPriceKwh());
        room.setWaterPriceM3(request.getWaterPriceM3());
        room.setElecKind(request.getElecKind());

        room.setStatus(RoomStatus.available);

        // 🔥 BƯỚC 1: Khởi tạo sẵn một mảng rỗng trong Room entity để tí nữa nhét vào
        List<RoomAmenity> amenityList = new ArrayList<>();
        room.setRoomAmenities(amenityList); // Nhớ check đúng tên hàm setRoomAmenities trong Room.java của bạn nha

        Room savedRoom = roomRepository.save(room);

        if (request.getAmenities() != null) {
            for (RoomAmenityRequest amtReq : request.getAmenities()) {
                RoomAmenity roomAmenity = new RoomAmenity();
                roomAmenity.setRoom(savedRoom);

                Amenity amenity = amenityRepository.findById(amtReq.getAmenityId())
                        .orElseThrow(() -> new RuntimeException("Tiện ích với ID " + amtReq.getAmenityId() + " không tồn tại"));

                roomAmenity.setAmenity(amenity);
                roomAmenity.setMonthlyFee(amtReq.getMonthlyFee());

                // Lưu vào bảng trung gian
                roomAmenityRepository.save(roomAmenity);

                // 🔥 BƯỚC 2: ÉP ĐỒNG BỘ HAI CHIỀU TRONG RAM - Nhét thẳng vào list của savedRoom
                savedRoom.getRoomAmenities().add(roomAmenity);
            }
        }

        // Trả về map DTO luôn từ đối tượng savedRoom đã được nạp đầy đủ tiện ích trong RAM
        return RoomResponse.fromEntity(savedRoom);
    }

    @Override
    @Transactional
    public RoomResponse updateRoom(Long roomId, RoomUpdateRequest request) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng trọ với ID: " + roomId));

        room.setRoomNumber(request.getRoomNumber());
        room.setAreaSqm(request.getAreaSqm());
        room.setMaxCapacity(request.getMaxCapacity());
        room.setBasePrice(request.getBasePrice());
        room.setElecPriceKwh(request.getElecPriceKwh());
        room.setWaterPriceM3(request.getWaterPriceM3());
        room.setElecKind(request.getElecKind());
        if (request.getStatus() != null) {
            room.setStatus(request.getStatus());
        }

        List<RoomAmenity> currentAmenities = roomAmenityRepository.findByRoomRoomId(roomId);
        List<RoomAmenityRequest> newAmenitiesReq = request.getAmenities() != null ? request.getAmenities() : new ArrayList<>();

        // Nhánh A: XÓA các tiện ích cũ không còn xuất hiện trong request mới
        List<RoomAmenity> toDelete = currentAmenities.stream()
                .filter(current -> newAmenitiesReq.stream()
                        .noneMatch(req -> req.getAmenityId().equals(current.getAmenity().getAmenityId())))
                .collect(Collectors.toList());
        roomAmenityRepository.deleteAll(toDelete);

        // 🔥 BƯỚC 3: Cập nhật lại danh sách hiện tại trong RAM sau khi đã lọc bỏ các phần tử bị xóa
        room.getRoomAmenities().removeIf(current -> newAmenitiesReq.stream()
                .noneMatch(req -> req.getAmenityId().equals(current.getAmenity().getAmenityId())));

        // Duyệt qua danh sách mới để chọn lọc giữa THÊM MỚI và CẬP NHẬT giá tiền
        for (RoomAmenityRequest req : newAmenitiesReq) {
            Optional<RoomAmenity> existingRelation = room.getRoomAmenities().stream()
                    .filter(current -> current.getAmenity().getAmenityId().equals(req.getAmenityId()))
                    .findFirst();

            if (existingRelation.isPresent()) {
                // Nhánh B: CẬP NHẬT giá tiền nếu có thay đổi
                RoomAmenity dbRoomAmenity = existingRelation.get();
                if (!dbRoomAmenity.getMonthlyFee().equals(req.getMonthlyFee())) {
                    dbRoomAmenity.setMonthlyFee(req.getMonthlyFee());
                    roomAmenityRepository.save(dbRoomAmenity);
                }
            } else {
                // Nhánh C: THÊM MỚI mối quan hệ
                RoomAmenity newRoomAmenity = new RoomAmenity();
                newRoomAmenity.setRoom(room);

                Amenity amenity = amenityRepository.findById(req.getAmenityId())
                        .orElseThrow(() -> new RuntimeException("Tiện ích với ID " + req.getAmenityId() + " không tồn tại"));
                newRoomAmenity.setAmenity(amenity);
                newRoomAmenity.setMonthlyFee(req.getMonthlyFee());

                roomAmenityRepository.save(newRoomAmenity);

                // 🔥 BƯỚC 4: ÉP ĐỒNG BỘ HAI CHIỀU TRONG RAM - Thêm tiện ích mới trực tiếp vào thực thể room
                room.getRoomAmenities().add(newRoomAmenity);
            }
        }

        Room updatedRoom = roomRepository.save(room);
        return RoomResponse.fromEntity(updatedRoom);
    }

    @Override
    public void updateRoomStatus(Long id, String newStatus) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng với ID: " + id));
        room.setStatus(RoomStatus.valueOf(newStatus.toLowerCase()));
        roomRepository.save(room);
    }

    @Override
    @Transactional
    public RoomResponse removeAmenityFromRoom(Long roomId, Long amenityId) {
        // 1. Kiểm tra phòng có tồn tại không
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng trọ!"));

        // 2. Tìm chính xác dòng liên kết giữa phòng này và tiện ích này trong bảng trung gian
        List<RoomAmenity> relations = roomAmenityRepository.findByRoomRoomId(roomId);

        RoomAmenity targetRelation = relations.stream()
                .filter(ra -> ra.getAmenity().getAmenityId().equals(amenityId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Phòng này hiện không sử dụng tiện ích này!"));

        // 3. Xóa dòng đó đi
        roomAmenityRepository.delete(targetRelation);

        roomAmenityRepository.flush();

        // CÁCH DỄ NHẤT: Tìm lại phòng từ DB sau khi đã xóa để đảm bảo danh sách sạch 100%
        Room freshRoom = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng trọ!"));

        // 4. Trả về thông tin phòng TƯƠI MỚI
        return RoomResponse.fromEntity(freshRoom);
    }
}