package tz.mtanav.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;
import tz.mtanav.user.Role;
import tz.mtanav.user.RoleName;
import tz.mtanav.user.RoleRepository;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class AuthOtpHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private BusinessRepository businessRepository;

    @BeforeEach
    void ensureRoles() {
        for (RoleName rn : List.of(RoleName.ROLE_CUSTOMER, RoleName.ROLE_BUSINESS_OWNER)) {
            if (roleRepository.findByName(rn).isEmpty()) {
                Role r = new Role();
                r.setName(rn);
                roleRepository.save(r);
            }
        }
    }

    @Test
    void testOtpRequestAndVerifyWithBusinessOwnerStep2Payload() throws Exception {
        Map<String, Object> otpRequestBody = Map.of(
                "phoneNumber", "+255712998877",
                "fullName", "Asha Bakari",
                "shopName", "Asha Fashion Sinza",
                "area", "Shekilango Road, Sinza",
                "latitude", -6.7841,
                "longitude", 39.2289
        );

        MvcResult reqResult = mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(otpRequestBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.purpose").value("REGISTER"))
                .andExpect(jsonPath("$.data.devCode").isNotEmpty())
                .andReturn();

        JsonNode reqJson = objectMapper.readTree(reqResult.getResponse().getContentAsString());
        String devCode = reqJson.path("data").path("devCode").asText();
        assertEquals(6, devCode.length());

        Map<String, Object> verifyBody = Map.of(
                "phoneNumber", "+255712998877",
                "code", devCode,
                "purpose", "REGISTER",
                "fullName", "Asha Bakari",
                "role", "BUSINESS_OWNER",
                "shopName", "Asha Fashion Sinza",
                "area", "Shekilango Road, Sinza",
                "latitude", -6.7841,
                "longitude", 39.2289
        );

        MvcResult verifyResult = mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.fullName").value("Asha Bakari"))
                .andReturn();

        long userId = objectMapper.readTree(verifyResult.getResponse().getContentAsString())
                .path("data").path("user").path("id").asLong();

        List<Business> businesses = businessRepository.findByOwnerId(userId);
        assertEquals(1, businesses.size());
        assertEquals("Asha Fashion Sinza", businesses.get(0).getName());
        assertEquals("Shekilango Road, Sinza", businesses.get(0).getAddress());
        assertEquals(-6.7841, businesses.get(0).getLatitude());
        assertEquals(39.2289, businesses.get(0).getLongitude());
    }

    @Test
    void testMissingEndpointReturnsClean404Json() throws Exception {
        mockMvc.perform(post("/api/auth/does-not-exist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Requested endpoint not found"));
    }
}
