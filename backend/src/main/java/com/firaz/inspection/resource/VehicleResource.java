package com.firaz.inspection.resource;

import java.util.List;

import com.firaz.inspection.dto.Envelope;
import com.firaz.inspection.dto.VehicleDto;
import com.firaz.inspection.service.VehicleService;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/api/v1/vehicles")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Vehicles")
public class VehicleResource {

	private final VehicleService vehicleService;

	public VehicleResource(VehicleService vehicleService) {
		this.vehicleService = vehicleService;
	}

	@GET
	@Operation(summary = "E1: list the 20 seeded vehicles")
	public Envelope<List<VehicleDto>> list() {
		return Envelope.ok("Vehicles retrieved successfully", vehicleService.list());
	}
}
