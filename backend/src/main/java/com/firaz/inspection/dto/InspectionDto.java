package com.firaz.inspection.dto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.firaz.inspection.entity.Inspection;
import com.firaz.inspection.entity.InspectionItem;

public record InspectionDto(
		UUID id,
		Long vehicleId,
		UUID clientId,
		String inspectorName,
		boolean hasKey,
		String status,
		int version,
		Instant createdAt,
		Instant updatedAt,
		List<ItemDto> items) {

	public static InspectionDto from(Inspection inspection) {
		List<ItemDto> items = new ArrayList<>();
		for (InspectionItem item : inspection.items) {
			items.add(ItemDto.from(item));
		}
		return new InspectionDto(
				inspection.id,
				inspection.vehicle.id,
				inspection.clientId,
				inspection.inspectorName,
				inspection.hasKey,
				inspection.status.name(),
				inspection.version,
				inspection.createdAt,
				inspection.updatedAt,
				items);
	}
}
