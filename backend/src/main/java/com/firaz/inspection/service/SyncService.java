package com.firaz.inspection.service;

import java.util.ArrayList;
import java.util.List;

import com.firaz.inspection.dto.SyncInspectionRequest;
import com.firaz.inspection.dto.SyncRequest;
import com.firaz.inspection.dto.SyncResponse;
import com.firaz.inspection.dto.SyncResult;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class SyncService {

	private final SyncItemProcessor processor;

	public SyncService(SyncItemProcessor processor) {
		this.processor = processor;
	}

	public SyncResponse sync(SyncRequest request) {
		List<SyncResult> results = new ArrayList<>();
		for (SyncInspectionRequest item : request.inspections()) {
			results.add(processor.process(item, request.deviceId()));
		}
		return new SyncResponse(results);
	}
}
