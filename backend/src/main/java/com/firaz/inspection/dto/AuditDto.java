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
		return new AuditDto(
				UUID.fromString(doc.getString("inspection_id")),
				doc.getString("action"),
				doc.getString("from_status"),
				doc.getString("to_status"),
				doc.getString("actor"),
				doc.getDate("at").toInstant(),
				doc.get("meta", Document.class));
	}
}
