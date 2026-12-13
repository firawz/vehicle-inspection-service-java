package com.firaz.inspection.dto;

import java.util.ArrayList;
import java.util.List;

import com.firaz.inspection.entity.InspectionStatus;
import com.firaz.inspection.error.ApiException;

// cursor null = mode offset (pakai page); cursor ada = mode keyset.
public record ListQuery(InspectionStatus status, Long vehicleId, int page, int limit, Cursor cursor) {

	public static final int DEFAULT_LIMIT = 10;
	public static final int MAX_LIMIT = 100;

	public static ListQuery parse(String status, String vehicleId, String page, String limit,
			String cursor) {
		List<FieldError> errors = new ArrayList<>();

		InspectionStatus parsedStatus = null;
		if (status != null && !status.isBlank()) {
			try {
				parsedStatus = InspectionStatus.valueOf(status);
			} catch (IllegalArgumentException e) {
				errors.add(new FieldError("status", "must be DRAFT, SUBMITTED, APPROVED or RECHECK"));
			}
		}

		Long parsedVehicleId = null;
		if (vehicleId != null && !vehicleId.isBlank()) {
			try {
				parsedVehicleId = Long.valueOf(vehicleId);
			} catch (NumberFormatException e) {
				errors.add(new FieldError("vehicle_id", "must be a number"));
			}
		}

		int parsedPage = parseWholeNumber(page, 1, "page", errors);
		// limit di atas 100 dipotong jadi 100. meta.limit di respons menunjukkan angka yang dipakai.
		int parsedLimit = Math.min(parseWholeNumber(limit, DEFAULT_LIMIT, "limit", errors), MAX_LIMIT);

		Cursor parsedCursor = null;
		if (cursor != null && !cursor.isBlank()) {
			if (page != null && !page.isBlank()) {
				errors.add(new FieldError("cursor", "use either page or cursor"));
			} else {
				parsedCursor = Cursor.decode(cursor);
				if (parsedCursor == null) {
					errors.add(new FieldError("cursor", "invalid cursor"));
				}
			}
		}

		if (!errors.isEmpty()) {
			throw ApiException.badRequest("Validation failed", errors);
		}
		return new ListQuery(parsedStatus, parsedVehicleId, parsedPage, parsedLimit, parsedCursor);
	}

	private static int parseWholeNumber(String value, int fallback, String field, List<FieldError> errors) {
		if (value == null || value.isBlank()) {
			return fallback;
		}
		try {
			int number = Integer.parseInt(value);
			if (number >= 1) {
				return number;
			}
		} catch (NumberFormatException e) {
			// jatuh ke error di bawah
		}
		errors.add(new FieldError(field, "must be a whole number of 1 or more"));
		return fallback;
	}
}
