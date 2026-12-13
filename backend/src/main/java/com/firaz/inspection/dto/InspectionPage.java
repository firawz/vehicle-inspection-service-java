package com.firaz.inspection.dto;

import java.util.List;

// total null di mode cursor (tanpa count); nextCursor null di halaman terakhir.
public record InspectionPage(List<InspectionSummaryDto> items, Long total, String nextCursor) {
}
