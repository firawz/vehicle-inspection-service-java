package com.firaz.inspection.dto;

import java.util.List;

public record InspectionPage(List<InspectionSummaryDto> items, long total) {
}
