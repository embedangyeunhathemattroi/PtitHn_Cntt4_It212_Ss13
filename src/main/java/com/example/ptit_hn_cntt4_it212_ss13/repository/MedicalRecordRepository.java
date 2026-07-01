package com.example.ptit_hn_cntt4_it212_ss13.repository;

import com.example.ptit_hn_cntt4_it212_ss13.model.MedicalRecord;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MedicalRecordRepository extends ListCrudRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByPatientId(Long patientId);
    List<MedicalRecord> findByDoctorId(Long doctorId);
    Optional<MedicalRecord> findByAppointmentId(Long appointmentId);
}
