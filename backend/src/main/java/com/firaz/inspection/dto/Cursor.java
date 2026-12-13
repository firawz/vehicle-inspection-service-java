package com.firaz.inspection.dto;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

// Penanda posisi untuk keyset pagination: base64url dari "<updated_at>|<id>" baris terakhir.
// Bagi klien isinya buram; hanya dikirim balik apa adanya.
public record Cursor(Instant updatedAt, UUID id) {

	public String encode() {
		String raw = updatedAt + "|" + id;
		return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
	}

	// Mengembalikan null kalau teksnya tidak bisa dibaca.
	public static Cursor decode(String value) {
		try {
			String raw = new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
			int bar = raw.indexOf('|');
			if (bar < 0) {
				return null;
			}
			return new Cursor(Instant.parse(raw.substring(0, bar)), UUID.fromString(raw.substring(bar + 1)));
		} catch (RuntimeException e) {
			return null;
		}
	}
}
