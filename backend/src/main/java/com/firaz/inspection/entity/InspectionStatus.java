package com.firaz.inspection.entity;

public enum InspectionStatus {
	DRAFT,
	SUBMITTED,
	APPROVED,
	RECHECK;

	// R4: perpindahan status yang sah. APPROVED sudah final, jadi tidak bisa ke mana-mana.
	public boolean canMoveTo(InspectionStatus target) {
		return switch (this) {
			case DRAFT -> target == SUBMITTED;
			case SUBMITTED -> target == APPROVED || target == RECHECK;
			case RECHECK -> target == SUBMITTED;
			case APPROVED -> false;
		};
	}
}
