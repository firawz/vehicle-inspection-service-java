package com.firaz.inspection.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.bson.Document;

public record AuditDto(
		UUID inspectionId,
		String action,
		String fromStatus,
		String toStatus,
		String actor,
		Instant at,
		Map<String, Object> meta) {

	public static AuditDto from(Document doc) {
		String inspectionId = doc.getString("inspection_id");
		return new AuditDto(
				inspectionId == null ? null : UUID.fromString(inspectionId),
				doc.getString("action"),
				doc.getString("from_status"),
				doc.getString("to_status"),
				doc.getString("actor"),
				doc.getDate("at").toInstant(),
				doc.get("meta", Document.class));
	}
}
