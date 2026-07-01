package com.example.ptit_hn_cntt4_it212_ss13.service;

import com.example.ptit_hn_cntt4_it212_ss13.dto.*;
import com.example.ptit_hn_cntt4_it212_ss13.exception.BadRequestException;
import com.example.ptit_hn_cntt4_it212_ss13.exception.ForbiddenException;
import com.example.ptit_hn_cntt4_it212_ss13.exception.ResourceNotFoundException;
import com.example.ptit_hn_cntt4_it212_ss13.model.*;
import com.example.ptit_hn_cntt4_it212_ss13.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MedicalRecordService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final DrugRepository drugRepository;

    @Transactional
    public MedicalRecordResponse createMedicalRecord(MedicalRecordRequest request, User currentDoctorUser) {
        if (!"DOCTOR".equals(currentDoctorUser.getRole())) {
            throw new ForbiddenException("Chỉ bác sĩ mới được phép tạo bệnh án và kê đơn thuốc");
        }

        Doctor doctor = doctorRepository.findByUserId(currentDoctorUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin bác sĩ"));

        Appointment appointment = appointmentRepository.findById(request.getAppointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn có ID: " + request.getAppointmentId()));

        if (!appointment.getDoctorId().equals(doctor.getId())) {
            throw new ForbiddenException("Bạn không phải bác sĩ được phân công cho ca khám này");
        }

        if (!Appointment.STATUS_CONFIRMED.equals(appointment.getStatus())) {
            throw new BadRequestException("Chỉ có thể tạo bệnh án cho lịch hẹn đã được CONFIRMED. Trạng thái hiện tại: " + appointment.getStatus());
        }

        // Validate drugs stock and gather details before writing database
        List<Drug> updatedDrugs = new ArrayList<>();
        if (request.getPrescriptionItems() != null) {
            for (PrescriptionItemRequest itemReq : request.getPrescriptionItems()) {
                Drug drug = drugRepository.findById(itemReq.getDrugId())
                        .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thuốc có ID: " + itemReq.getDrugId()));

                if (drug.getStockQuantity() < itemReq.getQuantity()) {
                    throw new BadRequestException("Số lượng thuốc '" + drug.getName() + "' trong kho không đủ. Yêu cầu: " +
                            itemReq.getQuantity() + ", hiện có: " + drug.getStockQuantity());
                }

                drug.setStockQuantity(drug.getStockQuantity() - itemReq.getQuantity());
                updatedDrugs.add(drug);
            }
        }

        // Save updated drug stocks
        for (Drug updatedDrug : updatedDrugs) {
            drugRepository.save(updatedDrug);
        }

        // Create MedicalRecord
        MedicalRecord record = MedicalRecord.builder()
                .appointmentId(appointment.getId())
                .patientId(appointment.getPatientId())
                .doctorId(appointment.getDoctorId())
                .symptoms(appointment.getSymptoms())
                .diagnosis(request.getDiagnosis())
                .treatmentPlan(request.getTreatmentPlan())
                .createdAt(LocalDateTime.now())
                .build();

        MedicalRecord savedRecord = medicalRecordRepository.save(record);

        // Update Appointment status to COMPLETED
        appointment.setStatus(Appointment.STATUS_COMPLETED);
        appointmentRepository.save(appointment);

        PrescriptionResponse prescriptionResponse = null;

        // Create Prescription if requested
        if (request.getPrescriptionItems() != null && !request.getPrescriptionItems().isEmpty()) {
            Prescription prescription = Prescription.builder()
                    .medicalRecordId(savedRecord.getId())
                    .notes(request.getNotes())
                    .build();

            Prescription savedPrescription = prescriptionRepository.save(prescription);
            List<PrescriptionItemResponse> itemResponses = new ArrayList<>();

            for (int i = 0; i < request.getPrescriptionItems().size(); i++) {
                PrescriptionItemRequest itemReq = request.getPrescriptionItems().get(i);
                Drug drug = updatedDrugs.get(i); // Already updated in list above

                PrescriptionItem pi = PrescriptionItem.builder()
                        .prescriptionId(savedPrescription.getId())
                        .drugId(drug.getId())
                        .quantity(itemReq.getQuantity())
                        .dosageInstruction(itemReq.getDosageInstruction())
                        .build();

                PrescriptionItem savedPi = prescriptionItemRepository.save(pi);

                itemResponses.add(PrescriptionItemResponse.builder()
                        .id(savedPi.getId())
                        .drugId(drug.getId())
                        .drugName(drug.getName())
                        .unit(drug.getUnit())
                        .strength(drug.getStrength())
                        .quantity(savedPi.getQuantity())
                        .dosageInstruction(savedPi.getDosageInstruction())
                        .build());
            }

            prescriptionResponse = PrescriptionResponse.builder()
                    .id(savedPrescription.getId())
                    .notes(savedPrescription.getNotes())
                    .items(itemResponses)
                    .build();
        }

        return mapToResponse(savedRecord, prescriptionResponse);
    }

    public List<MedicalRecordResponse> getMyMedicalRecords(User currentUser) {
        List<MedicalRecord> list;
        if ("PATIENT".equals(currentUser.getRole())) {
            Patient patient = patientRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân"));
            list = medicalRecordRepository.findByPatientId(patient.getId());
        } else if ("DOCTOR".equals(currentUser.getRole())) {
            Doctor doctor = doctorRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ"));
            list = medicalRecordRepository.findByDoctorId(doctor.getId());
        } else {
            // Receptionist sees all
            list = medicalRecordRepository.findAll();
        }

        List<MedicalRecordResponse> responses = new ArrayList<>();
        for (MedicalRecord rec : list) {
            responses.add(getMedicalRecordDetails(rec.getId(), currentUser));
        }
        return responses;
    }

    public MedicalRecordResponse getMedicalRecordDetails(Long recordId, User currentUser) {
        MedicalRecord record = medicalRecordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bệnh án có ID: " + recordId));

        // Ràng buộc bảo mật: Bệnh nhân chỉ xem được bệnh án của chính mình
        if ("PATIENT".equals(currentUser.getRole())) {
            Patient patient = patientRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân"));
            if (!record.getPatientId().equals(patient.getId())) {
                throw new ForbiddenException("Bạn không có quyền xem bệnh án của bệnh nhân khác");
            }
        }

        // Fetch prescription
        PrescriptionResponse prescriptionResponse = null;
        java.util.Optional<Prescription> prescriptionOpt = prescriptionRepository.findByMedicalRecordId(record.getId());
        if (prescriptionOpt.isPresent()) {
            Prescription prescription = prescriptionOpt.get();
            List<PrescriptionItem> items = prescriptionItemRepository.findByPrescriptionId(prescription.getId());
            List<PrescriptionItemResponse> itemResponses = new ArrayList<>();

            for (PrescriptionItem pi : items) {
                Drug drug = drugRepository.findById(pi.getDrugId()).orElse(null);
                itemResponses.add(PrescriptionItemResponse.builder()
                        .id(pi.getId())
                        .drugId(pi.getDrugId())
                        .drugName(drug != null ? drug.getName() : "N/A")
                        .unit(drug != null ? drug.getUnit() : "N/A")
                        .strength(drug != null ? drug.getStrength() : "N/A")
                        .quantity(pi.getQuantity())
                        .dosageInstruction(pi.getDosageInstruction())
                        .build());
            }

            prescriptionResponse = PrescriptionResponse.builder()
                    .id(prescription.getId())
                    .notes(prescription.getNotes())
                    .items(itemResponses)
                    .build();
        }

        return mapToResponse(record, prescriptionResponse);
    }

    private MedicalRecordResponse mapToResponse(MedicalRecord record, PrescriptionResponse prescriptionResponse) {
        Patient patient = patientRepository.findById(record.getPatientId()).orElse(null);
        String patientName = "N/A";
        if (patient != null) {
            User pUser = userRepository.findById(patient.getUserId()).orElse(null);
            if (pUser != null) {
                patientName = pUser.getFullName();
            }
        }

        Doctor doctor = doctorRepository.findById(record.getDoctorId()).orElse(null);
        String doctorName = "N/A";
        if (doctor != null) {
            User dUser = userRepository.findById(doctor.getUserId()).orElse(null);
            if (dUser != null) {
                doctorName = dUser.getFullName();
            }
        }

        Appointment appointment = appointmentRepository.findById(record.getAppointmentId()).orElse(null);
        String symptoms = appointment != null ? appointment.getSymptoms() : "N/A";

        return MedicalRecordResponse.builder()
                .id(record.getId())
                .appointmentId(record.getAppointmentId())
                .patientId(record.getPatientId())
                .patientName(patientName)
                .doctorId(record.getDoctorId())
                .doctorName(doctorName)
                .symptoms(symptoms)
                .diagnosis(record.getDiagnosis())
                .treatmentPlan(record.getTreatmentPlan())
                .createdAt(record.getCreatedAt())
                .prescription(prescriptionResponse)
                .build();
    }
}
