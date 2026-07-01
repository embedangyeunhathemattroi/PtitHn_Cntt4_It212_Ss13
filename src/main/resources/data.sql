-- Seed Users
-- Passwords will be matched in plaintext or simple mock password encoder for simplicity and speed
INSERT INTO users (id, username, password, role, full_name, phone, email) VALUES
(1, 'receptionist', 'password', 'RECEPTIONIST', 'Lễ tân Nguyễn Văn A', '0987654321', 'receptionist@smarthospital.vn'),
(2, 'doctor1', 'password', 'DOCTOR', 'BS. Nguyễn Văn Hùng', '0912345678', 'hung.nv@smarthospital.vn'),
(3, 'doctor2', 'password', 'DOCTOR', 'BS. Trần Thị Mai', '0923456789', 'mai.tt@smarthospital.vn'),
(4, 'patient1', 'password', 'PATIENT', 'Nguyễn Huy Hoàng', '0934567890', 'hoang.nh@gmail.com'),
(5, 'patient2', 'password', 'PATIENT', 'Lê Thị Thuỷ', '0945678901', 'thuy.lt@gmail.com');

-- Seed Patients
INSERT INTO patients (id, user_id, dob, gender, address) VALUES
(1, 4, '1995-05-15', 'Nam', 'Hà Nội'),
(2, 5, '2000-08-20', 'Nữ', 'Hải Phòng');

-- Seed Doctors
INSERT INTO doctors (id, user_id, specialty, qualification, consultation_fee) VALUES
(1, 2, 'Nội khoa', 'Thạc sĩ Bác sĩ', 150000.0),
(2, 3, 'Nhi khoa', 'Bác sĩ Chuyên khoa I', 200000.0);

-- Seed Drugs
INSERT INTO drugs (id, name, unit, strength, stock_quantity) VALUES
(1, 'Paracetamol', 'viên', '500mg', 100),
(2, 'Ibuprofen', 'viên', '400mg', 50),
(3, 'Amoxicillin', 'viên', '500mg', 30),
(4, 'Decolgen Syrup', 'chai', '60ml', 20);

-- Reset auto-increment sequences to prevent conflicts with seeded IDs
ALTER TABLE users ALTER COLUMN id RESTART WITH 100;
ALTER TABLE patients ALTER COLUMN id RESTART WITH 100;
ALTER TABLE doctors ALTER COLUMN id RESTART WITH 100;
ALTER TABLE appointments ALTER COLUMN id RESTART WITH 100;
ALTER TABLE drugs ALTER COLUMN id RESTART WITH 100;
ALTER TABLE medical_records ALTER COLUMN id RESTART WITH 100;
ALTER TABLE prescriptions ALTER COLUMN id RESTART WITH 100;
ALTER TABLE prescription_items ALTER COLUMN id RESTART WITH 100;

