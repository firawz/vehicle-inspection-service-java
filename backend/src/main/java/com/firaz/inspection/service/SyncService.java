package com.firaz.inspection.service;

import java.util.ArrayList;
import java.util.List;

import org.jboss.logging.Logger;

import com.firaz.inspection.dto.FieldError;
import com.firaz.inspection.dto.SyncInspectionRequest;
import com.firaz.inspection.dto.SyncRequest;
import com.firaz.inspection.dto.SyncResponse;
import com.firaz.inspection.dto.SyncResult;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class SyncService {

	private static final Logger LOG = Logger.getLogger(SyncService.class);

	private final SyncItemProcessor processor;

	public SyncService(SyncItemProcessor processor) {
		this.processor = processor;
	}

	public SyncResponse sync(SyncRequest request) {
		List<SyncResult> results = new ArrayList<>();
		List<SyncInspectionRequest> inspections = request.inspections();
		for (int i = 0; i < inspections.size(); i++) {
			SyncInspectionRequest item = inspections.get(i);
			try {
				results.add(processor.process(item, request.deviceId()));
			} catch (RuntimeException e) {
				LOG.errorf(e, "Sync item %d failed (client_id=%s)", i, item == null ? null : item.clientId());
				results.add(SyncResult.rejected(item == null ? null : item.clientId(), null, null,
						List.of(new FieldError("inspections[" + i + "]", "internal error, retry later"))));
			}
		}
		return new SyncResponse(results);
	}
}
