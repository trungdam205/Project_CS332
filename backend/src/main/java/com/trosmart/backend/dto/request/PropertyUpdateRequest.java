package com.trosmart.backend.dto.request;

import com.trosmart.backend.entity.ElecKind;
import com.trosmart.backend.entity.PropertyType;
import java.math.BigDecimal;

public class PropertyUpdateRequest {

    private String name;
    private String street;
    private String ward;
    private String district;
    private String city;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private PropertyType type;
    private BigDecimal basePrice;
    private BigDecimal waterPriceM3;
    private com.trosmart.backend.entity.ElecKind elecKind;
    private BigDecimal elecPriceKwh;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street;
    }

    public String getWard() {
        return ward;
    }

    public void setWard(String ward) {
        this.ward = ward;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public PropertyType getType() {
        return type;
    }

    public void setType(PropertyType type) {
        this.type = type;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public BigDecimal getWaterPriceM3() {
        return waterPriceM3;
    }

    public void setWaterPriceM3(BigDecimal waterPriceM3) {
        this.waterPriceM3 = waterPriceM3;
    }

    public ElecKind getElecKind() {
        return elecKind;
    }

    public void setElecKind(ElecKind elecKind) {
        this.elecKind = elecKind;
    }

    public BigDecimal getElecPriceKwh() {
        return elecPriceKwh;
    }

    public void setElecPriceKwh(BigDecimal elecPriceKwh) {
        this.elecPriceKwh = elecPriceKwh;
    }
}