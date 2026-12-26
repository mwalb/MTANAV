package tz.mtanav.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;
import tz.mtanav.user.Role;
import tz.mtanav.user.RoleName;
import tz.mtanav.user.RoleRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class GoogleAuthIntegrationTest {

    @Autowired
    private AuthService authService;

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
    void testGoogleSignInCustomerAndBusinessOwnerWithGps() {
        GoogleAuthRequest customerReq = new GoogleAuthRequest();
        customerReq.setEmail("amina.google@gmail.com");
        customerReq.setFullName("Amina Hassan");
        customerReq.setRole("CUSTOMER");

        AuthResponse customerResp = authService.authenticateWithGoogle(customerReq);
        assertNotNull(customerResp.getToken());
        assertEquals("amina.google@gmail.com", customerResp.getUser().getEmail());
        assertTrue(customerResp.getUser().getRoles().contains("ROLE_CUSTOMER"));

        GoogleAuthRequest ownerReq = new GoogleAuthRequest();
        ownerReq.setEmail("kariakoo.owner@gmail.com");
        ownerReq.setFullName("Musa Juma");
        ownerReq.setRole("BUSINESS_OWNER");
        ownerReq.setShopName("Musa Hardware Kariakoo");
        ownerReq.setAreaStreet("Swahili Street, Kariakoo");
        ownerReq.setLatitude(-6.8195);
        ownerReq.setLongitude(39.2764);

        AuthResponse ownerResp = authService.authenticateWithGoogle(ownerReq);
        assertNotNull(ownerResp.getToken());
        assertTrue(ownerResp.getUser().getRoles().contains("ROLE_BUSINESS_OWNER"));

        List<Business> createdBusinesses = businessRepository.findByOwnerId(ownerResp.getUser().getId());
        assertEquals(1, createdBusinesses.size());
        assertEquals("Musa Hardware Kariakoo", createdBusinesses.get(0).getName());
        assertEquals("Swahili Street, Kariakoo", createdBusinesses.get(0).getAddress());
        assertEquals(-6.8195, createdBusinesses.get(0).getLatitude());
        assertEquals(39.2764, createdBusinesses.get(0).getLongitude());
    }
}
