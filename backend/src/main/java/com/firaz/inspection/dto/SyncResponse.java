package com.firaz.inspection.dto;

import java.util.List;

public record SyncResponse(List<SyncResult> results) {
}
