package com.firaz.inspection.resource;

import java.util.List;

import com.firaz.inspection.dto.Envelope;
import com.firaz.inspection.dto.VehicleDto;
import com.firaz.inspection.service.VehicleService;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/api/v1/vehicles")
@Produces(MediaType.APPLICATION_JSON)
public class VehicleResource {

	private final VehicleService vehicleService;

	public VehicleResource(VehicleService vehicleService) {
		this.vehicleService = vehicleService;
	}

	@GET
	public Envelope<List<VehicleDto>> list() {
		return Envelope.ok("Vehicles retrieved successfully", vehicleService.list());
	}
}
