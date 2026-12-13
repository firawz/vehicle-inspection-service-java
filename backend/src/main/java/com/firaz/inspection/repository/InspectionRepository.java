package com.firaz.inspection.repository;

import java.util.UUID;

import com.firaz.inspection.entity.Inspection;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class InspectionRepository implements PanacheRepositoryBase<Inspection, UUID> {

	// Ambil inspeksi bersama kendaraan dan item-nya dalam satu query.
	public Inspection findWithItems(UUID id) {
		return find("select distinct i from Inspection i join fetch i.vehicle left join fetch i.items where i.id = ?1", id)
				.firstResult();
	}
}
