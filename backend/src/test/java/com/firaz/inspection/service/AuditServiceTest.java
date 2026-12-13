package com.firaz.inspection.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.firaz.inspection.dto.AuditDto;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class AuditServiceTest {

	@Inject
	AuditService audit;

	@Test
	void savesEventsAndReadsThemBackInOrder() {
		UUID id = UUID.randomUUID();
		audit.record(id, "STATUS_CHANGE", "DRAFT", "SUBMITTED", "rina", Map.of("note", "siap"));
		audit.record(id, "STATUS_CHANGE", "SUBMITTED", "APPROVED", "budi", null);

		List<AuditDto> events = audit.findByInspection(id);

		assertEquals(2, events.size());
		assertEquals("DRAFT", events.get(0).fromStatus());
		assertEquals("SUBMITTED", events.get(0).toStatus());
		assertEquals("rina", events.get(0).actor());
		assertEquals("siap", events.get(0).meta().get("note"));
		assertEquals("APPROVED", events.get(1).toStatus());
		assertTrue(events.get(1).meta().isEmpty());
		assertFalse(events.get(1).at().isBefore(events.get(0).at()));
	}

	@Test
	void keepsNullFromStatusAndOnlyReturnsOwnEvents() {
		UUID mine = UUID.randomUUID();
		audit.record(mine, "SYNC_CREATED", null, "DRAFT", "tablet-07", null);
		audit.record(UUID.randomUUID(), "STATUS_CHANGE", "DRAFT", "SUBMITTED", "x", null);

		List<AuditDto> events = audit.findByInspection(mine);

		assertEquals(1, events.size());
		assertNull(events.get(0).fromStatus());
		assertEquals("SYNC_CREATED", events.get(0).action());
	}
}
