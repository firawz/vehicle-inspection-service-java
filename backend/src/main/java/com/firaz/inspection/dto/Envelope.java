package com.firaz.inspection.dto;

public record Envelope<T>(boolean success, String message, T data) {

	public static <T> Envelope<T> ok(String message, T data) {
		return new Envelope<>(true, message, data);
	}
}
