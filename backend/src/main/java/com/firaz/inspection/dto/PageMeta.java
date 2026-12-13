package com.firaz.inspection.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

// Mode offset: page, limit, total. Mode cursor: hanya limit dan next_cursor.
// next_cursor hilang di halaman terakhir.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PageMeta(Integer page, int limit, Long total, String nextCursor) {
}
