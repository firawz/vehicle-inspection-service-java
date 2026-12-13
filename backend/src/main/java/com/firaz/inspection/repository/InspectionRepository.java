package com.firaz.inspection.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.firaz.inspection.dto.Cursor;
import com.firaz.inspection.entity.Inspection;
import com.firaz.inspection.entity.InspectionStatus;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.panache.common.Parameters;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;

@ApplicationScoped
public class InspectionRepository implements PanacheRepositoryBase<Inspection, UUID> {

	// Filter status dan vehicle_id bersifat opsional. Urut updated_at menurun; id sebagai pembeda
	// supaya urutan antar halaman stabil kalau ada dua baris dengan waktu yang sama.
	public PanacheQuery<Inspection> search(InspectionStatus status, Long vehicleId, Cursor cursor) {
		List<String> conditions = new ArrayList<>();
		Parameters params = new Parameters();
		if (status != null) {
			conditions.add("status = :status");
			params.and("status", status);
		}
		if (vehicleId != null) {
			conditions.add("vehicle.id = :vehicleId");
			params.and("vehicleId", vehicleId);
		}
		// Keyset: baris setelah cursor pada urutan updated_at menurun, id menaik. Arah campur, jadi tidak
		// bisa pakai row-value; "updatedAt <= :u" yang berlebih memberi PostgreSQL rentang pada indeks.
		if (cursor != null) {
			conditions.add("updatedAt <= :cursorUpdatedAt and (updatedAt < :cursorUpdatedAt"
					+ " or (updatedAt = :cursorUpdatedAt and id > :cursorId))");
			params.and("cursorUpdatedAt", cursor.updatedAt()).and("cursorId", cursor.id());
		}
		Sort sort = Sort.by("updatedAt", Sort.Direction.Descending).and("id");
		return find(String.join(" and ", conditions), sort, params);
	}

	public Inspection findByClientIdForUpdate(UUID clientId) {
		return find("clientId = ?1", clientId).withLock(LockModeType.PESSIMISTIC_WRITE).firstResult();
	}

	// Ambil inspeksi bersama kendaraan dan item-nya dalam satu query.
	public Inspection findWithItems(UUID id) {
		return find("select distinct i from Inspection i join fetch i.vehicle left join fetch i.items where i.id = ?1", id)
				.firstResult();
	}
}
