package com.firaz.inspection.entity;

import static com.firaz.inspection.entity.InspectionStatus.APPROVED;
import static com.firaz.inspection.entity.InspectionStatus.DRAFT;
import static com.firaz.inspection.entity.InspectionStatus.RECHECK;
import static com.firaz.inspection.entity.InspectionStatus.SUBMITTED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

// Unit test biasa: tanpa Quarkus, tanpa database.
class InspectionStatusTest {

	@Test
	void allowsOnlyTheFourLegalTransitions() {
		assertTrue(DRAFT.canMoveTo(SUBMITTED));
		assertTrue(SUBMITTED.canMoveTo(APPROVED));
		assertTrue(SUBMITTED.canMoveTo(RECHECK));
		assertTrue(RECHECK.canMoveTo(SUBMITTED));

		int legal = 0;
		for (InspectionStatus from : InspectionStatus.values()) {
			for (InspectionStatus to : InspectionStatus.values()) {
				if (from.canMoveTo(to)) {
					legal++;
				}
			}
		}
		assertEquals(4, legal);
	}

	@Test
	void approvedIsFinalAndStayingInPlaceIsIllegal() {
		for (InspectionStatus to : InspectionStatus.values()) {
			assertFalse(APPROVED.canMoveTo(to));
		}
		assertFalse(DRAFT.canMoveTo(DRAFT));
		assertFalse(DRAFT.canMoveTo(APPROVED));
		assertFalse(SUBMITTED.canMoveTo(DRAFT));
	}
}
