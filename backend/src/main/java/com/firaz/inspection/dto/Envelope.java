package com.firaz.inspection.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

public record Envelope<T>(
		boolean success,
		String message,
		T data,
		@JsonInclude(JsonInclude.Include.NON_NULL) PageMeta meta) {

	public static <T> Envelope<T> ok(String message, T data) {
		return new Envelope<>(true, message, data, null);
	}

	public static <T> Envelope<T> ok(String message, T data, PageMeta meta) {
		return new Envelope<>(true, message, data, meta);
	}
}
