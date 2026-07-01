package com.example.ptit_hn_cntt4_it212_ss13.repository;

import com.example.ptit_hn_cntt4_it212_ss13.model.Prescription;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PrescriptionRepository extends ListCrudRepository<Prescription, Long> {
    Optional<Prescription> findByMedicalRecordId(Long medicalRecordId);
}
