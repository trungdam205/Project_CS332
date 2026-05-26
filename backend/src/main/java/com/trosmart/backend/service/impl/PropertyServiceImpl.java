package com.trosmart.backend.service.impl;

import com.trosmart.backend.dto.request.PropertyCreateRequest;
import com.trosmart.backend.dto.request.PropertyUpdateRequest;
import com.trosmart.backend.dto.response.PropertyResponse;
import com.trosmart.backend.entity.Property;
import com.trosmart.backend.repository.PropertyRepository;
import com.trosmart.backend.service.PropertyService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PropertyServiceImpl implements PropertyService {

    private final PropertyRepository propertyRepository;

    public PropertyServiceImpl(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    @Override
    public List<PropertyResponse> getAllPropertiesByOwner(Long ownerId) {
        return propertyRepository.findAllByOwnerId(ownerId)
                .stream()
                .map(PropertyResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public PropertyResponse getPropertyById(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khu trọ với ID: " + id));
        return PropertyResponse.fromEntity(property);
    }

    @Override
    public PropertyResponse createProperty(PropertyCreateRequest request) {
        Property property = new Property();
        property.setOwnerId(1L); // Tạm fix cứng, sau này lấy từ Token
        property.setName(request.getName());
        property.setStreet(request.getStreet());
        property.setWard(request.getWard());
        property.setDistrict(request.getDistrict());
        property.setCity(request.getCity());
        property.setType(request.getType());

        Property savedProperty = propertyRepository.save(property);
        return PropertyResponse.fromEntity(savedProperty);
    }

    @Override
    public PropertyResponse updateProperty(Long id, PropertyUpdateRequest request) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khu trọ!"));

        property.setName(request.getName());
        property.setType(request.getType());
        // Có thể bổ sung thêm các trường cần sửa...

        Property updatedProperty = propertyRepository.save(property);
        return PropertyResponse.fromEntity(updatedProperty);
    }

    @Override
    public void deleteProperty(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khu trọ!"));
        property.setIsActive(false); // Xóa mềm
        propertyRepository.save(property);
    }
}