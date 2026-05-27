package com.trosmart.backend.service.impl;

import com.trosmart.backend.dto.request.AmenityRequest;
import com.trosmart.backend.dto.response.AmenityResponse;
import com.trosmart.backend.entity.Amenity;
import com.trosmart.backend.repository.AmenityRepository;
import com.trosmart.backend.service.AmenityService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AmenityServiceImpl implements AmenityService {

    private final AmenityRepository amenityRepository;

    public AmenityServiceImpl(AmenityRepository amenityRepository) {
        this.amenityRepository = amenityRepository;
    }

    @Override
    public List<AmenityResponse> getAllAmenities() {
        return amenityRepository.findAll().stream()
                .map(AmenityResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public AmenityResponse getAmenityById(Long id) {
        Amenity amenity = amenityRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tiện ích với ID: " + id));
        return AmenityResponse.fromEntity(amenity);
    }

    @Override
    public AmenityResponse createAmenity(AmenityRequest request) {
        Amenity amenity = new Amenity();
        amenity.setName(request.getName());
        amenity.setIcon(request.getIcon());

        Amenity savedAmenity = amenityRepository.save(amenity);
        return AmenityResponse.fromEntity(savedAmenity);
    }

    @Override
    public AmenityResponse updateAmenity(Long id, AmenityRequest request) {
        Amenity amenity = amenityRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tiện ích với ID: " + id));

        amenity.setName(request.getName());
        amenity.setIcon(request.getIcon());

        Amenity updatedAmenity = amenityRepository.save(amenity);
        return AmenityResponse.fromEntity(updatedAmenity);
    }

    @Override
    public void deleteAmenity(Long id) {
        // Kiểm tra xem có tồn tại không trước khi xóa
        if (!amenityRepository.existsById(id)) {
            throw new RuntimeException("Không tìm thấy tiện ích với ID: " + id);
        }
        amenityRepository.deleteById(id);
    }
}