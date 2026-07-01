package com.example.ptit_hn_cntt4_it212_ss13.service;

import com.example.ptit_hn_cntt4_it212_ss13.dto.*;
import com.example.ptit_hn_cntt4_it212_ss13.exception.BadRequestException;
import com.example.ptit_hn_cntt4_it212_ss13.exception.ResourceNotFoundException;
import com.example.ptit_hn_cntt4_it212_ss13.model.Doctor;
import com.example.ptit_hn_cntt4_it212_ss13.model.Patient;
import com.example.ptit_hn_cntt4_it212_ss13.model.User;
import com.example.ptit_hn_cntt4_it212_ss13.repository.DoctorRepository;
import com.example.ptit_hn_cntt4_it212_ss13.repository.PatientRepository;
import com.example.ptit_hn_cntt4_it212_ss13.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    @Transactional
    public LoginResponse registerPatient(RegisterRequest request) {
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new BadRequestException("Username '" + request.getUsername() + "' đã tồn tại trên hệ thống");
        }

        // Create User entity
        User user = User.builder()
                .username(request.getUsername())
                .password(request.getPassword()) // Plaintext for mock implementation simplicity
                .role("PATIENT")
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .build();

        User savedUser = userRepository.save(user);

        // Create Patient profile
        Patient patient = Patient.builder()
                .userId(savedUser.getId())
                .dob(request.getDob())
                .gender(request.getGender())
                .address(request.getAddress())
                .build();
        patientRepository.save(patient);

        String token = savedUser.getUsername() + "-token";

        return LoginResponse.builder()
                .token(token)
                .username(savedUser.getUsername())
                .role(savedUser.getRole())
                .fullName(savedUser.getFullName())
                .build();
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BadRequestException("Tài khoản hoặc mật khẩu không chính xác"));

        if (!user.getPassword().equals(request.getPassword())) {
            throw new BadRequestException("Tài khoản hoặc mật khẩu không chính xác");
        }

        String token = user.getUsername() + "-token";

        return LoginResponse.builder()
                .token(token)
                .username(user.getUsername())
                .role(user.getRole())
                .fullName(user.getFullName())
                .build();
    }

    public List<DoctorDTO> getAllDoctors() {
        List<Doctor> doctors = doctorRepository.findAll();
        List<DoctorDTO> dtos = new ArrayList<>();
        for (Doctor doctor : doctors) {
            User user = userRepository.findById(doctor.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin cơ bản cho bác sĩ có ID: " + doctor.getId()));
            dtos.add(DoctorDTO.builder()
                    .id(doctor.getId())
                    .userId(doctor.getUserId())
                    .fullName(user.getFullName())
                    .phone(user.getPhone())
                    .email(user.getEmail())
                    .specialty(doctor.getSpecialty())
                    .qualification(doctor.getQualification())
                    .consultationFee(doctor.getConsultationFee())
                    .build());
        }
        return dtos;
    }
}
