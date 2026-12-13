package com.firaz.inspection.resource;

import java.util.List;
import java.util.UUID;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.ResponseStatus;

import com.firaz.inspection.dto.AuditDto;
import com.firaz.inspection.dto.CreateInspectionRequest;
import com.firaz.inspection.dto.Envelope;
import com.firaz.inspection.dto.ErrorEnvelope;
import com.firaz.inspection.dto.InspectionDto;
import com.firaz.inspection.dto.InspectionPage;
import com.firaz.inspection.dto.InspectionSummaryDto;
import com.firaz.inspection.dto.ListQuery;
import com.firaz.inspection.dto.PageMeta;
import com.firaz.inspection.dto.SyncRequest;
import com.firaz.inspection.dto.SyncResponse;
import com.firaz.inspection.dto.TransitionRequest;
import com.firaz.inspection.dto.UpdateInspectionRequest;
import com.firaz.inspection.service.InspectionService;
import com.firaz.inspection.service.SyncService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/api/v1/inspections")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Inspections")
public class InspectionResource {

	private final InspectionService inspectionService;
	private final SyncService syncService;

	public InspectionResource(InspectionService inspectionService, SyncService syncService) {
		this.inspectionService = inspectionService;
		this.syncService = syncService;
	}

	@POST
	@ResponseStatus(201)
	@Operation(summary = "E2: create a DRAFT inspection (rules R1 to R3)")
	@APIResponse(responseCode = "201", description = "Inspection created", content = @Content(schema = @Schema(ref = "EnvelopeInspectionDto")))
	@APIResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	@APIResponse(responseCode = "404", description = "Vehicle not found", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	public Envelope<InspectionDto> create(@NotNull @Valid CreateInspectionRequest request) {
		return Envelope.ok("Inspection created successfully", inspectionService.create(request));
	}

	@POST
	@Path("/sync")
	@Operation(summary = "E7: sync a batch from an offline device. Idempotent by client_id; each inspection is processed on its own")
	@APIResponse(responseCode = "200", description = "One result per inspection, in request order: CREATED, UPDATED, DUPLICATE, CONFLICT or REJECTED")
	@APIResponse(responseCode = "400", description = "Body has no inspections array", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	public Envelope<SyncResponse> sync(@NotNull @Valid SyncRequest request) {
		return Envelope.ok("Sync processed successfully", syncService.sync(request));
	}

	@GET
	@Operation(summary = "E5: list inspections, newest update first")
	@APIResponse(responseCode = "200", description = "One page of inspections. meta has page, limit and total (offset mode) or limit only (cursor mode), plus next_cursor unless this is the last page")
	@APIResponse(responseCode = "400", description = "Invalid status, vehicle_id, page, limit or cursor", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	public Envelope<List<InspectionSummaryDto>> list(
			@Parameter(description = "DRAFT, SUBMITTED, APPROVED or RECHECK") @QueryParam("status") String status,
			@Parameter(description = "Only inspections of this vehicle") @QueryParam("vehicle_id") String vehicleId,
			@Parameter(description = "Starts at 1, default 1. Cannot be combined with cursor") @QueryParam("page") String page,
			@Parameter(description = "Default 10, maximum 100") @QueryParam("limit") String limit,
			@Parameter(description = "Opaque keyset cursor: meta.next_cursor of the previous response. Replaces page; meta then has only limit and next_cursor") @QueryParam("cursor") String cursor) {
		ListQuery query = ListQuery.parse(status, vehicleId, page, limit, cursor);
		InspectionPage result = inspectionService.list(query);
		boolean keyset = query.cursor() != null;
		return Envelope.ok("Inspections retrieved successfully", result.items(),
				new PageMeta(keyset ? null : query.page(), query.limit(), result.total(), result.nextCursor()));
	}

	@GET
	@Path("/{id}")
	@Operation(summary = "E4: get an inspection with its items")
	@APIResponse(responseCode = "200", description = "Inspection found")
	@APIResponse(responseCode = "404", description = "Inspection not found", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	public Envelope<InspectionDto> get(@PathParam("id") UUID id) {
		return Envelope.ok("Inspection retrieved successfully", inspectionService.get(id));
	}

	@GET
	@Path("/{id}/audit")
	@Operation(summary = "E8: audit log of an inspection, oldest first (from MongoDB)")
	@APIResponse(responseCode = "200", description = "Audit events, oldest first")
	@APIResponse(responseCode = "404", description = "Inspection not found", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	public Envelope<List<AuditDto>> audit(@PathParam("id") UUID id) {
		return Envelope.ok("Audit log retrieved successfully", inspectionService.audit(id));
	}

	@POST
	@Path("/{id}/transition")
	@Operation(summary = "E6: move an inspection to another status (rules R4, R5, R7)")
	@APIResponse(responseCode = "200", description = "Status changed")
	@APIResponse(responseCode = "400", description = "Unknown status, or R5: points not filled", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	@APIResponse(responseCode = "404", description = "Inspection not found", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	@APIResponse(responseCode = "409", description = "R4: illegal transition", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	public Envelope<InspectionDto> transition(@PathParam("id") UUID id, @NotNull @Valid TransitionRequest request) {
		return Envelope.ok("Inspection status updated successfully", inspectionService.transition(id, request));
	}

	@PUT
	@Path("/{id}")
	@Operation(summary = "E3: update a DRAFT or RECHECK inspection (version required, items replace all items)")
	@APIResponse(responseCode = "200", description = "Inspection updated")
	@APIResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	@APIResponse(responseCode = "404", description = "Inspection not found", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	@APIResponse(responseCode = "409", description = "R6: status cannot be modified, or stale version", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
	public Envelope<InspectionDto> update(@PathParam("id") UUID id, @NotNull @Valid UpdateInspectionRequest request) {
		return Envelope.ok("Inspection updated successfully", inspectionService.update(id, request));
	}
}
