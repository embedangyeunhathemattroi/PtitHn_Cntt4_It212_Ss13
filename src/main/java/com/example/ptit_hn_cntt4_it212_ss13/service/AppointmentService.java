package com.example.ptit_hn_cntt4_it212_ss13.service;

import com.example.ptit_hn_cntt4_it212_ss13.dto.AppointmentRequest;
import com.example.ptit_hn_cntt4_it212_ss13.dto.AppointmentResponse;
import com.example.ptit_hn_cntt4_it212_ss13.exception.BadRequestException;
import com.example.ptit_hn_cntt4_it212_ss13.exception.ForbiddenException;
import com.example.ptit_hn_cntt4_it212_ss13.exception.ResourceNotFoundException;
import com.example.ptit_hn_cntt4_it212_ss13.model.Appointment;
import com.example.ptit_hn_cntt4_it212_ss13.model.Doctor;
import com.example.ptit_hn_cntt4_it212_ss13.model.Patient;
import com.example.ptit_hn_cntt4_it212_ss13.model.User;
import com.example.ptit_hn_cntt4_it212_ss13.repository.AppointmentRepository;
import com.example.ptit_hn_cntt4_it212_ss13.repository.DoctorRepository;
import com.example.ptit_hn_cntt4_it212_ss13.repository.PatientRepository;
import com.example.ptit_hn_cntt4_it212_ss13.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;

    @Transactional
    public AppointmentResponse createAppointment(AppointmentRequest request, User currentUser) {
        if (!"PATIENT".equals(currentUser.getRole())) {
            throw new ForbiddenException("Chỉ bệnh nhân mới được đặt lịch hẹn");
        }

        Patient patient = patientRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin bệnh nhân của bạn"));

        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ yêu cầu"));

        LocalDateTime appTime = request.getAppointmentTime();
        if (appTime.isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Thời gian hẹn khám phải ở tương lai");
        }

        // 1-hour window check (overlapping booking slots)
        LocalDateTime start = appTime.minusMinutes(59);
        LocalDateTime end = appTime.plusMinutes(59);

        // Check patient overlap
        long patientOverlap = appointmentRepository.countOverlappingPatientAppointments(patient.getId(), doctor.getId(), start, end);
        if (patientOverlap > 0) {
            throw new BadRequestException("Bạn đã đặt một lịch khám khác với bác sĩ này trong khoảng thời gian này rồi");
        }

        // Check doctor overlap
        long doctorOverlap = appointmentRepository.countOverlappingDoctorAppointments(doctor.getId(), start, end);
        if (doctorOverlap > 0) {
            throw new BadRequestException("Bác sĩ đã có lịch hẹn được đặt ở khung giờ này. Vui lòng chọn khung giờ khác.");
        }

        Appointment appointment = Appointment.builder()
                .patientId(patient.getId())
                .doctorId(doctor.getId())
                .appointmentTime(appTime)
                .symptoms(request.getSymptoms())
                .status(Appointment.STATUS_PENDING)
                .build();

        Appointment saved = appointmentRepository.save(appointment);
        return mapToResponse(saved);
    }

    @Transactional
    public AppointmentResponse approveAppointment(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn có ID: " + appointmentId));

        if (!Appointment.STATUS_PENDING.equals(appointment.getStatus())) {
            throw new BadRequestException("Chỉ có thể duyệt lịch hẹn ở trạng thái PENDING. Trạng thái hiện tại: " + appointment.getStatus());
        }

        appointment.setStatus(Appointment.STATUS_CONFIRMED);
        Appointment saved = appointmentRepository.save(appointment);
        return mapToResponse(saved);
    }

    @Transactional
    public AppointmentResponse cancelAppointment(Long appointmentId, String reason, User currentUser) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn có ID: " + appointmentId));

        // Ràng buộc hủy: Bệnh nhân chỉ hủy lịch của chính mình, Lễ tân hủy lịch bất kỳ
        if ("PATIENT".equals(currentUser.getRole())) {
            Patient patient = patientRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân"));
            if (!appointment.getPatientId().equals(patient.getId())) {
                throw new ForbiddenException("Bạn không thể hủy lịch hẹn của bệnh nhân khác");
            }
        }

        if (Appointment.STATUS_COMPLETED.equals(appointment.getStatus()) || Appointment.STATUS_CANCELLED.equals(appointment.getStatus())) {
            throw new BadRequestException("Không thể hủy lịch hẹn đã hoàn thành hoặc đã bị hủy");
        }

        appointment.setStatus(Appointment.STATUS_CANCELLED);
        appointment.setCancelReason(reason != null ? reason : "Hủy lịch bởi người dùng");
        Appointment saved = appointmentRepository.save(appointment);
        return mapToResponse(saved);
    }

    public List<AppointmentResponse> getMyAppointments(User currentUser) {
        List<Appointment> list;
        if ("PATIENT".equals(currentUser.getRole())) {
            Patient patient = patientRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân"));
            list = appointmentRepository.findByPatientId(patient.getId());
        } else if ("DOCTOR".equals(currentUser.getRole())) {
            Doctor doctor = doctorRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ"));
            list = appointmentRepository.findByDoctorId(doctor.getId());
        } else {
            // Receptionist can see all
            list = appointmentRepository.findAll();
        }

        List<AppointmentResponse> responses = new ArrayList<>();
        for (Appointment app : list) {
            responses.add(mapToResponse(app));
        }
        return responses;
    }

    public List<AppointmentResponse> getAllAppointments() {
        List<Appointment> list = appointmentRepository.findAll();
        List<AppointmentResponse> responses = new ArrayList<>();
        for (Appointment app : list) {
            responses.add(mapToResponse(app));
        }
        return responses;
    }

    private AppointmentResponse mapToResponse(Appointment appointment) {
        Patient patient = patientRepository.findById(appointment.getPatientId()).orElse(null);
        String patientName = "N/A";
        if (patient != null) {
            User pUser = userRepository.findById(patient.getUserId()).orElse(null);
            if (pUser != null) {
                patientName = pUser.getFullName();
            }
        }

        Doctor doctor = doctorRepository.findById(appointment.getDoctorId()).orElse(null);
        String doctorName = "N/A";
        if (doctor != null) {
            User dUser = userRepository.findById(doctor.getUserId()).orElse(null);
            if (dUser != null) {
                doctorName = dUser.getFullName();
            }
        }

        return AppointmentResponse.builder()
                .id(appointment.getId())
                .patientId(appointment.getPatientId())
                .patientName(patientName)
                .doctorId(appointment.getDoctorId())
                .doctorName(doctorName)
                .appointmentTime(appointment.getAppointmentTime())
                .symptoms(appointment.getSymptoms())
                .status(appointment.getStatus())
                .cancelReason(appointment.getCancelReason())
                .build();
    }
}
