package com.firaz.inspection.resource;

import java.util.List;
import java.util.UUID;

import com.firaz.inspection.dto.AuditDto;
import com.firaz.inspection.dto.CreateInspectionRequest;
import com.firaz.inspection.dto.Envelope;
import com.firaz.inspection.dto.InspectionDto;
import com.firaz.inspection.dto.TransitionRequest;
import com.firaz.inspection.dto.UpdateInspectionRequest;
import com.firaz.inspection.service.InspectionService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/v1/inspections")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InspectionResource {

	private final InspectionService inspectionService;

	public InspectionResource(InspectionService inspectionService) {
		this.inspectionService = inspectionService;
	}

	@POST
	public Response create(@NotNull @Valid CreateInspectionRequest request) {
		InspectionDto created = inspectionService.create(request);
		return Response.status(201)
				.entity(Envelope.ok("Inspection created successfully", created))
				.build();
	}

	@GET
	@Path("/{id}")
	public Envelope<InspectionDto> get(@PathParam("id") UUID id) {
		return Envelope.ok("Inspection retrieved successfully", inspectionService.get(id));
	}

	@GET
	@Path("/{id}/audit")
	public Envelope<List<AuditDto>> audit(@PathParam("id") UUID id) {
		return Envelope.ok("Audit log retrieved successfully", inspectionService.audit(id));
	}

	@POST
	@Path("/{id}/transition")
	public Envelope<InspectionDto> transition(@PathParam("id") UUID id, @NotNull @Valid TransitionRequest request) {
		return Envelope.ok("Inspection status updated successfully", inspectionService.transition(id, request));
	}

	@PUT
	@Path("/{id}")
	public Envelope<InspectionDto> update(@PathParam("id") UUID id, @NotNull @Valid UpdateInspectionRequest request) {
		return Envelope.ok("Inspection updated successfully", inspectionService.update(id, request));
	}
}
