package com.example.ptit_hn_cntt4_it212_ss13;

import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class SmartHospitalIntegrationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    public void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(this.webApplicationContext).build();
    }

    // Helper to parse ID from simple JSON response string
    private Long parseIdFromJson(String json) {
        // e.g. {"id":5,"patientId":...} or {"id": 5}
        int startIdx = json.indexOf("\"id\":");
        if (startIdx == -1) {
            return null;
        }
        startIdx += 5;
        int endIdx = json.indexOf(",", startIdx);
        if (endIdx == -1) {
            endIdx = json.indexOf("}", startIdx);
        }
        String idStr = json.substring(startIdx, endIdx).replace("\"", "").replace(":", "").trim();
        return Long.parseLong(idStr);
    }

    @Test
    @Order(1)
    public void testAuthRegisterAndLogin() throws Exception {
        // 1. Register a new patient
        String registerJson = "{"
                + "\"username\":\"testpatient\","
                + "\"password\":\"password\","
                + "\"fullName\":\"Bệnh nhân thử nghiệm\","
                + "\"phone\":\"0909090909\","
                + "\"email\":\"testpatient@gmail.com\","
                + "\"dob\":\"1998-12-10\","
                + "\"gender\":\"Nam\","
                + "\"address\":\"Hồ Chí Minh\""
                + "}";

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andReturn();
        System.out.println("!!! REG STATUS: " + regRes.getResponse().getStatus());
        System.out.println("!!! REG BODY: " + regRes.getResponse().getContentAsString());
        if (regRes.getResponse().getStatus() != 201) {
            throw new AssertionError("Register failed: " + regRes.getResponse().getContentAsString());
        }

        // 2. Register existing username -> Expect BAD REQUEST
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message", containsString("đã tồn tại")));

        // 3. Login success
        String loginJson = "{\"username\":\"testpatient\",\"password\":\"password\"}";

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", is("testpatient-token")))
                .andExpect(jsonPath("$.role", is("PATIENT")));

        // 4. Login fail with incorrect password
        String loginFailJson = "{\"username\":\"testpatient\",\"password\":\"wrongpassword\"}";
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginFailJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("chính xác")));
    }

    @Test
    @Order(2)
    public void testDoctorListAndProfileAccess() throws Exception {
        // 1. Get doctors list (authenticated patient1)
        mockMvc.perform(get("/api/users/doctors")
                        .header("Authorization", "Bearer patient1-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$[0].fullName", is("BS. Nguyễn Văn Hùng")))
                .andExpect(jsonPath("$[0].specialty", is("Nội khoa")));

        // 2. Get profile (authenticated doctor1)
        mockMvc.perform(get("/api/users/profile")
                        .header("Authorization", "Bearer doctor1-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("doctor1")))
                .andExpect(jsonPath("$.role", is("DOCTOR")))
                .andExpect(jsonPath("$.fullName", is("BS. Nguyễn Văn Hùng")));

        // 3. Get profile (no authentication token) -> Expect UNAUTHORIZED
        mockMvc.perform(get("/api/users/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("Unauthorized")));
    }

    @Test
    @Order(3)
    public void testAppointmentBookingAndConstraints() throws Exception {
        LocalDateTime futureTime = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);

        // 1. Book appointment (patient1, doctor1)
        String appRequestJson = "{"
                + "\"doctorId\":1,"
                + "\"appointmentTime\":\"" + futureTime.toString() + "\","
                + "\"symptoms\":\"Đau dạ dày nhẹ, sốt nhẹ\""
                + "}";

        MvcResult result = mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer patient1-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appRequestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andExpect(jsonPath("$.doctorName", is("BS. Nguyễn Văn Hùng")))
                .andExpect(jsonPath("$.patientName", is("Nguyễn Huy Hoàng")))
                .andReturn();

        String responseContent = result.getResponse().getContentAsString();
        Long appointmentId = parseIdFromJson(responseContent);

        // 2. Try booking overlap for the same doctor at the same slot by patient2 -> Expect BAD REQUEST
        String overlapRequestJson = "{"
                + "\"doctorId\":1,"
                + "\"appointmentTime\":\"" + futureTime.plusMinutes(10).toString() + "\","
                + "\"symptoms\":\"Ho khan\""
                + "}";

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer patient2-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overlapRequestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("khung giờ này")));

        // 3. Book different hour slot for doctor1 by patient2 -> Expect success
        String validRequestJson = "{"
                + "\"doctorId\":1,"
                + "\"appointmentTime\":\"" + futureTime.plusHours(2).toString() + "\","
                + "\"symptoms\":\"Ho khan\""
                + "}";
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer patient2-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson))
                .andExpect(status().isCreated());

        // 4. Approve appointment (receptionist)
        mockMvc.perform(put("/api/appointments/" + appointmentId + "/approve")
                        .header("Authorization", "Bearer receptionist-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CONFIRMED")));

        // 5. Patient cancel appointment
        LocalDateTime anotherFutureTime = LocalDateTime.now().plusDays(3).withHour(15).withMinute(0);
        String cancelableAppRequest = "{"
                + "\"doctorId\":1,"
                + "\"appointmentTime\":\"" + anotherFutureTime.toString() + "\","
                + "\"symptoms\":\"Đau dạ dày\""
                + "}";

        MvcResult cancelableApp = mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer patient1-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cancelableAppRequest))
                .andExpect(status().isCreated())
                .andReturn();

        Long cancelId = parseIdFromJson(cancelableApp.getResponse().getContentAsString());

        String cancelBody = "{\"reason\":\"Bận việc đột xuất\"}";

        mockMvc.perform(put("/api/appointments/" + cancelId + "/cancel")
                        .header("Authorization", "Bearer patient1-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cancelBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")))
                .andExpect(jsonPath("$.cancelReason", is("Bận việc đột xuất")));
    }

    @Test
    @Order(4)
    public void testMedicalRecordAndPrescriptionValidation() throws Exception {
        LocalDateTime appTime = LocalDateTime.now().plusDays(4).withHour(9).withMinute(0);
        
        // 1. Create a pending appointment
        String appRequest = "{"
                + "\"doctorId\":2,"
                + "\"appointmentTime\":\"" + appTime.toString() + "\","
                + "\"symptoms\":\"Ho khan kéo dài, sốt cao ở trẻ\""
                + "}";

        MvcResult appResult = mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer patient2-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appRequest))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = parseIdFromJson(appResult.getResponse().getContentAsString());

        // Try diagnosing PENDING appointment -> Expect BAD REQUEST
        String recordRequest = "{"
                + "\"appointmentId\":" + appId + ","
                + "\"diagnosis\":\"Viêm họng cấp\","
                + "\"treatmentPlan\":\"Nghỉ ngơi, uống nhiều nước\""
                + "}";

        mockMvc.perform(post("/api/medical-records")
                        .header("Authorization", "Bearer doctor2-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("CONFIRMED")));

        // Approve appointment first
        mockMvc.perform(put("/api/appointments/" + appId + "/approve")
                        .header("Authorization", "Bearer receptionist-token"))
                .andExpect(status().isOk());

        // Try diagnosing by Doctor 1 (wrong doctor) -> Expect FORBIDDEN
        mockMvc.perform(post("/api/medical-records")
                        .header("Authorization", "Bearer doctor1-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordRequest))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("phân công")));

        // Try diagnosing with prescription exceeding drug stock (Decolgen Syrup stock is 20)
        String overStockRecordRequest = "{"
                + "\"appointmentId\":" + appId + ","
                + "\"diagnosis\":\"Viêm họng cấp\","
                + "\"treatmentPlan\":\"Nghỉ ngơi, uống nhiều nước\","
                + "\"notes\":\"Kê đơn siro ho\","
                + "\"prescriptionItems\":[{\"drugId\":4,\"quantity\":25,\"dosageInstruction\":\"Uống 5ml mỗi ngày\"}]"
                + "}";

        mockMvc.perform(post("/api/medical-records")
                        .header("Authorization", "Bearer doctor2-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overStockRecordRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("trong kho không đủ")));

        // Diagnose with valid prescription (Decolgen Syrup quantity 3)
        String validRecordRequest = "{"
                + "\"appointmentId\":" + appId + ","
                + "\"diagnosis\":\"Viêm họng cấp\","
                + "\"treatmentPlan\":\"Nghỉ ngơi, uống nhiều nước\","
                + "\"notes\":\"Kê đơn siro ho\","
                + "\"prescriptionItems\":[{\"drugId\":4,\"quantity\":3,\"dosageInstruction\":\"Uống 5ml sau ăn sáng/tối\"}]"
                + "}";

        MvcResult recordResult = mockMvc.perform(post("/api/medical-records")
                        .header("Authorization", "Bearer doctor2-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRecordRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.diagnosis", is("Viêm họng cấp")))
                .andExpect(jsonPath("$.prescription.items", hasSize(1)))
                .andExpect(jsonPath("$.prescription.items[0].drugName", is("Decolgen Syrup")))
                .andExpect(jsonPath("$.prescription.items[0].quantity", is(3)))
                .andReturn();

        Long recordId = parseIdFromJson(recordResult.getResponse().getContentAsString());

        // 2. Patient view their medical records -> Expect SUCCESS
        mockMvc.perform(get("/api/medical-records/my")
                        .header("Authorization", "Bearer patient2-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].patientName", is("Lê Thị Thuỷ")))
                .andExpect(jsonPath("$[0].prescription.items[0].drugName", is("Decolgen Syrup")));

        // 3. Patient1 attempts to view Patient2's medical record -> Expect FORBIDDEN
        mockMvc.perform(get("/api/medical-records/" + recordId)
                        .header("Authorization", "Bearer patient1-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("bệnh nhân khác")));
    }
}
