package com.firaz.inspection.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ChecklistService {

	// point_code -> section, sesuai urutan di checklist.json
	private final Map<String, String> sectionByPoint = new LinkedHashMap<>();

	public ChecklistService(ObjectMapper mapper) {
		try (InputStream in = getClass().getResourceAsStream("/checklist.json")) {
			if (in == null) {
				throw new IllegalStateException("checklist.json not found in resources");
			}
			JsonNode root = mapper.readTree(in);
			for (JsonNode point : root.get("vehicle_types").get("CAR")) {
				sectionByPoint.put(point.get("point_code").asText(), point.get("section").asText());
			}
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot read checklist.json", e);
		}
	}

	public boolean isValidPoint(String pointCode) {
		return sectionByPoint.containsKey(pointCode);
	}

	public String sectionOf(String pointCode) {
		return sectionByPoint.get(pointCode);
	}

	public List<String> allPointCodes() {
		return List.copyOf(sectionByPoint.keySet());
	}
}
