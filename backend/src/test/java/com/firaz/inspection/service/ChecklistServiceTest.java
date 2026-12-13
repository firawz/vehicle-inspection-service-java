package com.firaz.inspection.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class ChecklistServiceTest {

	@Inject
	ChecklistService checklist;

	@Test
	void loadsFourteenPointsInFileOrder() {
		assertEquals(14, checklist.allPointCodes().size());
		assertEquals("EXT_FRONT", checklist.allPointCodes().get(0));
		assertEquals("ENG_BAY", checklist.allPointCodes().get(13));
	}

	@Test
	void recognizesValidAndInvalidPoints() {
		assertTrue(checklist.isValidPoint("INT_TRUNK"));
		assertFalse(checklist.isValidPoint("SALAH"));
		assertFalse(checklist.isValidPoint(null));
	}

	@Test
	void mapsPointsToSections() {
		assertEquals("EXTERIOR", checklist.sectionOf("EXT_ROOF"));
		assertEquals("INTERIOR", checklist.sectionOf("INT_DRIVER_AREA"));
		assertEquals("ENGINE", checklist.sectionOf("ENG_STARTUP"));
		assertNull(checklist.sectionOf("SALAH"));
	}
}
