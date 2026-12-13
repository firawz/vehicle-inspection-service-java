package com.firaz.inspection.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.firaz.inspection.entity.Vehicle;

public record VehicleDto(
        Long id,
        @JsonProperty("plate_number") String plateNumber,
        String type,
        String brand,
        String model,
        Integer year) {

    public static VehicleDto from(Vehicle v) {
        return new VehicleDto(v.id, v.plateNumber, v.type, v.brand, v.model, v.year);
    }
}