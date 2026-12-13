package com.firaz.inspection.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "inspection")
public class Inspection {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	public UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "vehicle_id", nullable = false)
	public Vehicle vehicle;

	@Column(name = "client_id", unique = true)
	public UUID clientId;

	@Column(name = "inspector_name", nullable = false)
	public String inspectorName;

	@Column(name = "has_key", nullable = false)
	public boolean hasKey;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	public InspectionStatus status = InspectionStatus.DRAFT;

	@Column(nullable = false)
	public int version = 1;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	public Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	public Instant updatedAt;

	@OneToMany(mappedBy = "inspection", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	public List<InspectionItem> items = new ArrayList<>();
}
