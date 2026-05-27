package com.trosmart.backend.service.impl;

import com.trosmart.backend.dto.request.RoomAmenityPatchRequest;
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
                .filter(room -> room.getDeletedAt() == null) // chỉ lấy phòng chưa bị xóa mềm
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
                .filter(room -> room.getDeletedAt() == null)
                .map(RoomResponse::fromEntity)
                .collect(Collectors.toList());


    }

    @Override
    public RoomResponse getRoomById(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng với ID: " + id));
        // Kiểm tra phòng đã bị xóa mềm hay không
        if (room.getDeletedAt() != null) {
            throw new RuntimeException("Phòng này đã bị xóa!");
        }
        return RoomResponse.fromEntity(room);
    }

    @Override
    @Transactional
    public RoomResponse createRoom(RoomCreateRequest request) {
        Property property = propertyRepository.findById(request.getPropertyId())
                .orElseThrow(() -> new RuntimeException("Khu trọ không tồn tại!"));

        // Chặn tạo phòng nếu khu trọ đã bị xóa mềm
        if (property.getDeletedAt() != null) {
            throw new RuntimeException("Không thể thêm phòng vào khu trọ đã bị xóa!");
        }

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

        Room updatedRoom = roomRepository.save(room);
        return RoomResponse.fromEntity(updatedRoom);
    }

    @Override
    @Transactional
    public RoomResponse patchAmenityForRoom(Long roomId, RoomAmenityPatchRequest request) {
        if (request == null || request.getAmenityId() == null) {
            throw new RuntimeException("amenityId là bắt buộc");
        }
        if (request.getMonthlyFee() == null) {
            throw new RuntimeException("monthlyFee là bắt buộc");
        }

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng trọ với ID: " + roomId));

        // Chặn patch amenity nếu phòng đã bị xóa mềm
        if (room.getDeletedAt() != null) {
            throw new RuntimeException("Không thể cập nhật tiện ích của phòng đã bị xóa!");
        }

        Amenity amenity = amenityRepository.findById(request.getAmenityId())
                .orElseThrow(() -> new RuntimeException("Tiện ích với ID " + request.getAmenityId() + " không tồn tại"));

        // Tìm quan hệ hiện có trong DB
        List<RoomAmenity> current = roomAmenityRepository.findByRoomRoomId(roomId);
        Optional<RoomAmenity> existing = current.stream()
                .filter(ra -> ra.getAmenity() != null && ra.getAmenity().getAmenityId().equals(request.getAmenityId()))
                .findFirst();

        if (existing.isPresent()) {
            RoomAmenity ra = existing.get();
            ra.setMonthlyFee(request.getMonthlyFee());
            roomAmenityRepository.save(ra);
        } else {
            RoomAmenity ra = new RoomAmenity();
            ra.setRoom(room);
            ra.setAmenity(amenity);
            ra.setMonthlyFee(request.getMonthlyFee());
            roomAmenityRepository.save(ra);

            // đồng bộ list trong RAM (phòng hợp response map đúng)
            if (room.getRoomAmenities() != null) {
                room.getRoomAmenities().add(ra);
            }
        }

        // reload room để đảm bảo amenities (EAGER) cập nhật
        Room updated = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng trọ với ID: " + roomId));
        return RoomResponse.fromEntity(updated);
    }

    @Override
    public void updateRoomStatus(Long id, String newStatus) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng với ID: " + id));

        try {
            RoomStatus status = RoomStatus.valueOf(newStatus.toUpperCase());
            room.setStatus(status);
            roomRepository.save(room);
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Trạng thái phòng không hợp lệ: " + newStatus + ". Các trạng thái hợp lệ: available, rented, maintenance");
        }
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

        // Xóa quan hệ trong DB
        roomAmenityRepository.delete(targetRelation);
        roomAmenityRepository.flush();

        Room freshRoom = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng trọ!"));

        // 4. Trả về thông tin phòng TƯƠI MỚI
        return RoomResponse.fromEntity(freshRoom);

    }

    @Override
    @Transactional
    public void deleteRoomSoft(Long roomId) {
        System.out.println(">>> CHECK LOG: Da chay vao ham xoa mem voi ID: " + roomId);
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng trọ để xóa!"));

        // Chỉ đánh dấu mốc thời gian xóa chứ không gọi lệnh delete của repository
        room.setDeletedAt(java.time.LocalDateTime.now());
        roomRepository.save(room);
    }

    @Override
    @Transactional
    public void deletePropertySoft(Long propertyId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khu trọ để xóa!"));

        // 1. Xóa mềm khu trọ
        property.setDeletedAt(java.time.LocalDateTime.now());
        propertyRepository.save(property);

        // 2. Cascade bằng cơm: Tự động quét và xóa mềm toàn bộ phòng thuộc khu trọ này
        List<Room> rooms = roomRepository.findAllByProperty_PropertyId(propertyId);
        for (Room room : rooms) {
            room.setDeletedAt(java.time.LocalDateTime.now());
            roomRepository.save(room);
            roomRepository.flush();
        }
    }
}
