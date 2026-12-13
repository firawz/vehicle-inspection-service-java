package com.firaz.inspection.dto;

import java.util.List;

public record ItemRequest(String pointCode, String condition, String note, List<String> photoRefs) {
}
