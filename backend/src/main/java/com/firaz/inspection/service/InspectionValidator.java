package com.firaz.inspection.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.firaz.inspection.dto.FieldError;
import com.firaz.inspection.dto.ItemRequest;
import com.firaz.inspection.entity.ItemCondition;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class InspectionValidator {

	private final ChecklistService checklist;

	public InspectionValidator(ChecklistService checklist) {
		this.checklist = checklist;
	}

	// R1 (point_code dan condition sah), R2 (ENGINE tanpa kunci), R3 (note dan foto).
	public List<FieldError> validateItems(boolean hasKey, List<ItemRequest> items) {
		List<FieldError> errors = new ArrayList<>();
		Set<String> seen = new HashSet<>();

		for (int i = 0; i < items.size(); i++) {
			ItemRequest item = items.get(i);
			String code = item.pointCode();

			if (code == null || code.isBlank()) {
				errors.add(new FieldError("items[" + i + "].point_code", "point_code is required"));
				continue;
			}

			String field = "items." + code;

			if (!checklist.isValidPoint(code)) {
				errors.add(new FieldError(field, "unknown point_code"));
				continue;
			}
			if (!seen.add(code)) {
				errors.add(new FieldError(field, "duplicate point_code"));
				continue;
			}

			ItemCondition condition = parseCondition(item.condition());
			if (condition == null) {
				errors.add(new FieldError(field, "condition must be GOOD, MINOR_DAMAGE, MAJOR_DAMAGE or NOT_INSPECTABLE"));
				continue;
			}

			if (!hasKey && "ENGINE".equals(checklist.sectionOf(code)) && condition != ItemCondition.NOT_INSPECTABLE) {
				errors.add(new FieldError(field, "ENGINE points must be NOT_INSPECTABLE when has_key is false"));
			}
			if (condition == ItemCondition.NOT_INSPECTABLE && (item.note() == null || item.note().isBlank())) {
				errors.add(new FieldError(field, "note is required for NOT_INSPECTABLE"));
			}
			if (condition == ItemCondition.MAJOR_DAMAGE && (item.photoRefs() == null || item.photoRefs().isEmpty())) {
				errors.add(new FieldError(field, "photo_refs needs at least one entry for MAJOR_DAMAGE"));
			}
		}
		return errors;
	}

	// R5: untuk SUBMITTED, ke-14 titik checklist harus sudah ada. Satu error untuk tiap titik yang kurang.
	public List<FieldError> missingPoints(Collection<String> filledPointCodes) {
		List<FieldError> errors = new ArrayList<>();
		for (String code : checklist.allPointCodes()) {
			if (!filledPointCodes.contains(code)) {
				errors.add(new FieldError("items." + code, "point is not filled"));
			}
		}
		return errors;
	}

	private ItemCondition parseCondition(String value) {
		if (value == null) {
			return null;
		}
		try {
			return ItemCondition.valueOf(value);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
