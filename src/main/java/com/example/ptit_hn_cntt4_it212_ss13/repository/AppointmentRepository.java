package com.example.ptit_hn_cntt4_it212_ss13.repository;

import com.example.ptit_hn_cntt4_it212_ss13.model.Appointment;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AppointmentRepository extends ListCrudRepository<Appointment, Long> {
    List<Appointment> findByDoctorId(Long doctorId);

    List<Appointment> findByPatientId(Long patientId);

    @Query("SELECT COUNT(*) FROM appointments WHERE doctor_id = :doctorId AND status IN ('PENDING', 'CONFIRMED') AND appointment_time > :start AND appointment_time < :end")
    long countOverlappingDoctorAppointments(@Param("doctorId") Long doctorId, 
                                            @Param("start") LocalDateTime start, 
                                            @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(*) FROM appointments WHERE patient_id = :patientId AND doctor_id = :doctorId AND status IN ('PENDING', 'CONFIRMED') AND appointment_time > :start AND appointment_time < :end")
    long countOverlappingPatientAppointments(@Param("patientId") Long patientId, 
                                             @Param("doctorId") Long doctorId, 
                                             @Param("start") LocalDateTime start, 
                                             @Param("end") LocalDateTime end);
}
