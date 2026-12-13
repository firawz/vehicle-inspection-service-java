package com.firaz.inspection.dto;

import com.firaz.inspection.entity.Vehicle;

public record VehicleDto(
        Long id,
        String plateNumber,
        String type,
        String brand,
        String model,
        Integer year) {

    public static VehicleDto from(Vehicle v) {
        return new VehicleDto(v.id, v.plateNumber, v.type, v.brand, v.model, v.year);
    }
}
