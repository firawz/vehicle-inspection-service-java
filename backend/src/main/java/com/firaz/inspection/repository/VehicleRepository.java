package com.firaz.inspection.repository;

import java.util.List;

import com.firaz.inspection.entity.Vehicle;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class VehicleRepository implements PanacheRepository<Vehicle> {

	public List<Vehicle> findAllOrderedById() {
		return listAll(Sort.by("id"));
	}
}
