package com.firaz.inspection.dto;

import java.time.Instant;
import java.util.UUID;

import com.firaz.inspection.entity.Inspection;

// Versi ringkas untuk daftar (E5): tanpa items, supaya halaman tidak ikut memuat tiap item.
public record InspectionSummaryDto(
		UUID id,
		Long vehicleId,
		UUID clientId,
		String inspectorName,
		boolean hasKey,
		String status,
		int version,
		Instant createdAt,
		Instant updatedAt) {

	public static InspectionSummaryDto from(Inspection inspection) {
		return new InspectionSummaryDto(
				inspection.id,
				inspection.vehicle.id,
				inspection.clientId,
				inspection.inspectorName,
				inspection.hasKey,
				inspection.status.name(),
				inspection.version,
				inspection.createdAt,
				inspection.updatedAt);
	}
}
