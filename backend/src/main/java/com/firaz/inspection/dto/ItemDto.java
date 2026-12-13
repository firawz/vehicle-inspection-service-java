package com.firaz.inspection.dto;

import java.util.List;

import com.firaz.inspection.entity.InspectionItem;

public record ItemDto(String pointCode, String condition, String note, List<String> photoRefs) {

	public static ItemDto from(InspectionItem item) {
		return new ItemDto(item.pointCode, item.condition.name(), item.note, item.photoRefs);
	}
}
