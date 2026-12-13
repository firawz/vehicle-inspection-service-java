package com.firaz.inspection.service;

import java.util.List;

import com.firaz.inspection.dto.VehicleDto;
import com.firaz.inspection.repository.VehicleRepository;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class VehicleService {

	private final VehicleRepository vehicleRepository;

	public VehicleService(VehicleRepository vehicleRepository) {
		this.vehicleRepository = vehicleRepository;
	}

	public List<VehicleDto> list() {
		return vehicleRepository.findAllOrderedById().stream()
				.map(VehicleDto::from)
				.toList();
	}
}
