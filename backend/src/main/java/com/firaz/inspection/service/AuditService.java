package com.firaz.inspection.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bson.Document;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import com.firaz.inspection.dto.AuditDto;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

// Audit log disimpan di MongoDB. Append-only: hanya ada insert dan baca, tidak ada update atau delete.
@ApplicationScoped
public class AuditService {

	private final MongoCollection<Document> collection;

	@Inject
	public AuditService(MongoClient mongoClient,
			@ConfigProperty(name = "quarkus.mongodb.database") String database) {
		this.collection = mongoClient.getDatabase(database).getCollection("audit_logs");
		
		this.collection.createIndex(Indexes.ascending("inspection_id", "at"));
	}

	public void record(UUID inspectionId, String action, String fromStatus, String toStatus,
			String actor, Map<String, Object> meta) {
		Document doc = new Document()
				.append("inspection_id", inspectionId == null ? null : inspectionId.toString())
				.append("action", action)
				.append("from_status", fromStatus)
				.append("to_status", toStatus)
				.append("actor", actor)
				.append("at", new Date())
				.append("meta", meta == null ? new Document() : new Document(meta));
		collection.insertOne(doc);
	}

	// Urut waktu naik. Kalau waktunya sama, urutan insert (_id) yang menentukan.
	public List<AuditDto> findByInspection(UUID inspectionId) {
		List<AuditDto> result = new ArrayList<>();
		for (Document doc : collection.find(Filters.eq("inspection_id", inspectionId.toString()))
				.sort(Sorts.ascending("at", "_id"))) {
			result.add(AuditDto.from(doc));
		}
		return result;
	}
}
