package tz.mtanav.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;
import tz.mtanav.business.VerificationStatus;
import tz.mtanav.security.JwtTokenProvider;
import tz.mtanav.user.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final int OTP_MAX_ATTEMPTS = 5;

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AuthOtpCodeRepository otpCodeRepository;
    private final OtpDeliveryService otpDeliveryService;
    private final BusinessRepository businessRepository;

    @Value("${mtanav.google.client-id:}")
    private String googleClientId;

    @Value("${mtanav.google.allow-dev-fallback:true}")
    private boolean allowGoogleDevFallback;

    // TODO: RE-ENABLE BEFORE PRODUCTION
    private boolean devBypassAuthChecks = true;

    private final RestTemplate restTemplate = new RestTemplate();

    public AuthResponse login(LoginRequest request) {
        String identifier = request.resolvedIdentifier();
        if (identifier.isBlank()) {
            throw new IllegalArgumentException("Email or phone number is required");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(identifier, request.getPassword())
        );

        String token = tokenProvider.generateToken(authentication);
        User user = findUserByIdentifier(identifier)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (devBypassAuthChecks && !user.isPhoneVerified()) {
            user.setPhoneVerified(true);
            user.setActive(true);
            user = userRepository.save(user);
        }

        return AuthResponse.builder()
                .token(token)
                .user(mapToUserDto(user))
                .build();
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email already in use");
        }

        String normalizedPhone = null;
        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isBlank()) {
            normalizedPhone = PhoneUtils.normalizeTzPhone(request.getPhoneNumber());
            if (!normalizedPhone.isEmpty() && userRepository.existsByPhoneNumber(normalizedPhone)) {
                throw new IllegalArgumentException("Phone number is already registered");
            }
        }

        RoleName requestedRole = resolveRoleName(request.getRole());
        Role role = roleRepository.findByName(requestedRole)
                .orElseThrow(() -> new IllegalStateException("Default role not found"));

        Set<Role> roles = new HashSet<>();
        roles.add(role);

        // TODO: RE-ENABLE BEFORE PRODUCTION
        // When devBypassAuthChecks is true, automatically mark new users as verified and enabled
        User user = User.builder()
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .phoneNumber(normalizedPhone != null && !normalizedPhone.isEmpty() ? normalizedPhone : null)
                .phoneVerified(devBypassAuthChecks || true)
                .active(true)
                .roles(roles)
                .build();

        User saved = userRepository.save(user);

        if (requestedRole == RoleName.ROLE_BUSINESS_OWNER) {
            String shopName = (request.getShopName() != null && !request.getShopName().isBlank())
                    ? request.getShopName().trim()
                    : request.getFullName().trim() + "'s Shop";
            String areaStreet = (request.getAreaStreet() != null && !request.getAreaStreet().isBlank())
                    ? request.getAreaStreet().trim()
                    : "Main Street";
            String city = (request.getCity() != null && !request.getCity().isBlank())
                    ? request.getCity().trim()
                    : "Dar es Salaam";
            double lat = request.getLatitude() != null ? request.getLatitude() : -6.8182;
            double lng = request.getLongitude() != null ? request.getLongitude() : 39.2778;

            Business business = Business.builder()
                    .owner(saved)
                    .name(shopName)
                    .phone(saved.getPhoneNumber() != null ? saved.getPhoneNumber() : "+255700000000")
                    .email(saved.getEmail())
                    .verificationStatus(VerificationStatus.VERIFIED)
                    .supportsDelivery(true)
                    .supportsPickup(true)
                    .latitude(lat)
                    .longitude(lng)
                    .address(areaStreet)
                    .street(areaStreet)
                    .city(city)
                    .country("Tanzania")
                    .rating(5.0)
                    .reviewCount(1)
                    .paidPhotoAllowance(10)
                    .shopViews(0)
                    .mapClicks(0)
                    .whatsappLeads(0)
                    .build();
            businessRepository.save(business);
        }

        String token = tokenProvider.generateTokenForUser(saved);
        return AuthResponse.builder()
                .token(token)
                .user(mapToUserDto(saved))
                .build();
    }

    @Transactional
    public OtpRequestResponse requestOtp(OtpRequest request) {
        String normalizedPhone = PhoneUtils.normalizeTzPhone(request.getPhoneNumber());
        if (!PhoneUtils.isValidTzPhone(normalizedPhone)) {
            throw new IllegalArgumentException("Enter a valid Tanzanian phone number (+255 followed by 9 digits)");
        }

        String rawPurpose = request.getPurpose();
        String purpose;
        if (rawPurpose == null || rawPurpose.isBlank()) {
            boolean hasSignupFields = (request.getFullName() != null && !request.getFullName().isBlank())
                    || (request.getShopName() != null && !request.getShopName().isBlank());
            purpose = hasSignupFields ? "REGISTER" : "LOGIN";
        } else {
            purpose = rawPurpose.trim().toUpperCase();
        }
        if (!Set.of("LOGIN", "REGISTER", "RESET_PASSWORD").contains(purpose)) {
            throw new IllegalArgumentException("Unsupported OTP purpose: " + purpose);
        }

        boolean userExists = findUserByPhone(normalizedPhone).isPresent();
        if (("LOGIN".equals(purpose) || "RESET_PASSWORD".equals(purpose)) && !userExists) {
            throw new IllegalArgumentException("No account found for this phone number. Please create an account first.");
        }
        if ("REGISTER".equals(purpose) && userExists) {
            throw new IllegalArgumentException("An account with this phone number already exists. Please sign in instead.");
        }

        // Invalidate any previous unconsumed code for this phone & purpose
        otpCodeRepository.findTopByPhoneNumberAndPurposeAndConsumedFalseOrderByCreatedAtDesc(normalizedPhone, purpose)
                .ifPresent(prev -> {
                    prev.setConsumed(true);
                    otpCodeRepository.save(prev);
                });

        String rawCode = otpDeliveryService.generateSixDigitCode();
        AuthOtpCode otp = AuthOtpCode.builder()
                .phoneNumber(normalizedPhone)
                .codeHash(passwordEncoder.encode(rawCode))
                .purpose(purpose)
                .expiresAt(OffsetDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES))
                .consumed(false)
                .attempts(0)
                .build();
        otpCodeRepository.save(otp);

        otpDeliveryService.sendCode(normalizedPhone, rawCode, purpose, request.getChannel());

        return OtpRequestResponse.builder()
                .phoneNumber(normalizedPhone)
                .purpose(purpose)
                .expiresInSeconds(OTP_EXPIRY_MINUTES * 60)
                .message("Verification code sent via WhatsApp / SMS")
                .devCode(otpDeliveryService.shouldExposeDevCode() ? rawCode : null)
                .build();
    }

    @Transactional
    public AuthResponse verifyOtp(OtpVerifyRequest request) {
        String normalizedPhone = PhoneUtils.normalizeTzPhone(request.getPhoneNumber());
        if (!PhoneUtils.isValidTzPhone(normalizedPhone)) {
            throw new IllegalArgumentException("Invalid phone number");
        }
        String purpose = request.getPurpose().trim().toUpperCase();
        String code = request.getCode().trim();
        if (!code.matches("^[0-9]{6}$")) {
            throw new IllegalArgumentException("Enter the 6-digit verification code");
        }

        validateAndConsumeOtp(normalizedPhone, purpose, code);

        if ("LOGIN".equals(purpose)) {
            User user = findUserByPhone(normalizedPhone)
                    .orElseThrow(() -> new IllegalArgumentException("No account found for this phone number"));
            if (!user.isPhoneVerified()) {
                user.setPhoneVerified(true);
                user = userRepository.save(user);
            }
            return AuthResponse.builder()
                    .token(tokenProvider.generateTokenForUser(user))
                    .user(mapToUserDto(user))
                    .build();
        }

        if ("REGISTER".equals(purpose)) {
            if (findUserByPhone(normalizedPhone).isPresent()) {
                throw new IllegalArgumentException("Phone number is already registered");
            }
            String fullName = request.getFullName() != null ? request.getFullName().trim() : "";
            if (fullName.isBlank()) {
                throw new IllegalArgumentException("Full name is required");
            }

            RoleName roleName = resolveRoleName(request.getRole());
            if (roleName == RoleName.ROLE_BUSINESS_OWNER) {
                String shopName = request.getShopName() != null ? request.getShopName().trim() : "";
                String areaStreet = request.getAreaStreet() != null ? request.getAreaStreet().trim() : "";
                if (shopName.isBlank() || areaStreet.isBlank()) {
                    throw new IllegalArgumentException("Shop name and area/street are required for business accounts");
                }
            }

            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new IllegalStateException("Role not found: " + roleName));
            Set<Role> roles = new HashSet<>();
            roles.add(role);

            String email = PhoneUtils.toPhoneDerivedEmail(normalizedPhone);
            if (userRepository.existsByEmail(email)) {
                email = normalizedPhone.replaceAll("[^0-9]", "") + "_" + UUID.randomUUID().toString().substring(0, 6) + "@mtanav.tz";
            }

            User user = User.builder()
                    .email(email)
                    .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .fullName(fullName)
                    .phoneNumber(normalizedPhone)
                    .phoneVerified(true)
                    .active(true)
                    .roles(roles)
                    .build();
            user = userRepository.save(user);

            if (roleName == RoleName.ROLE_BUSINESS_OWNER) {
                String shopName = request.getShopName().trim();
                String areaStreet = request.getAreaStreet().trim();
                String city = (request.getCity() != null && !request.getCity().isBlank())
                        ? request.getCity().trim()
                        : "Dar es Salaam";

                double lat = request.getLatitude() != null ? request.getLatitude() : -6.8182;
                double lng = request.getLongitude() != null ? request.getLongitude() : 39.2778;

                Business business = Business.builder()
                        .owner(user)
                        .name(shopName)
                        .phone(normalizedPhone)
                        .email(user.getEmail())
                        .verificationStatus(VerificationStatus.UNVERIFIED)
                        .supportsDelivery(true)
                        .supportsPickup(true)
                        .latitude(lat)
                        .longitude(lng)
                        .address(areaStreet)
                        .street(areaStreet)
                        .city(city)
                        .country("Tanzania")
                        .rating(0.0)
                        .reviewCount(0)
                        .paidPhotoAllowance(0)
                        .shopViews(0)
                        .mapClicks(0)
                        .whatsappLeads(0)
                        .build();
                businessRepository.save(business);
            }

            return AuthResponse.builder()
                    .token(tokenProvider.generateTokenForUser(user))
                    .user(mapToUserDto(user))
                    .build();
        }

        throw new IllegalArgumentException("Unsupported OTP verification purpose: " + purpose);
    }

    @Transactional
    public AuthResponse authenticateWithGoogle(GoogleAuthRequest request) {
        String verifiedSub = null;
        String verifiedEmail = null;
        String verifiedName = null;

        if (request.getIdToken() != null && !request.getIdToken().isBlank()) {
            try {
                String encoded = URLEncoder.encode(request.getIdToken().trim(), StandardCharsets.UTF_8);
                @SuppressWarnings("unchecked")
                Map<String, Object> tokenInfo = restTemplate.getForObject(
                        "https://oauth2.googleapis.com/tokeninfo?id_token=" + encoded,
                        Map.class
                );
                if (tokenInfo == null || tokenInfo.get("email") == null) {
                    throw new IllegalArgumentException("Invalid Google ID token");
                }
                if (googleClientId != null && !googleClientId.isBlank()) {
                    String aud = String.valueOf(tokenInfo.getOrDefault("aud", ""));
                    if (!googleClientId.trim().equals(aud)) {
                        throw new IllegalArgumentException("Google token audience mismatch");
                    }
                }
                verifiedSub = tokenInfo.get("sub") != null ? tokenInfo.get("sub").toString() : null;
                verifiedEmail = tokenInfo.get("email").toString().trim().toLowerCase();
                verifiedName = tokenInfo.get("name") != null ? tokenInfo.get("name").toString().trim() : null;
            } catch (IllegalArgumentException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new IllegalArgumentException("Could not verify Google ID token");
            }
        } else if (request.getAccessToken() != null && !request.getAccessToken().isBlank()) {
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.setBearerAuth(request.getAccessToken().trim());
                HttpEntity<Void> entity = new HttpEntity<>(headers);
                @SuppressWarnings("unchecked")
                ResponseEntity<Map> resp = restTemplate.exchange(
                        "https://www.googleapis.com/oauth2/v3/userinfo",
                        HttpMethod.GET,
                        entity,
                        Map.class
                );
                Map<String, Object> userInfo = resp.getBody();
                if (userInfo == null || userInfo.get("email") == null) {
                    throw new IllegalArgumentException("Invalid Google access token");
                }
                verifiedSub = userInfo.get("sub") != null ? userInfo.get("sub").toString() : null;
                verifiedEmail = userInfo.get("email").toString().trim().toLowerCase();
                verifiedName = userInfo.get("name") != null ? userInfo.get("name").toString().trim() : null;
            } catch (IllegalArgumentException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new IllegalArgumentException("Could not verify Google access token");
            }
        } else {
            boolean devFallbackAllowed = allowGoogleDevFallback && (googleClientId == null || googleClientId.isBlank());
            if (!devFallbackAllowed) {
                throw new IllegalArgumentException("Google authentication token is required");
            }
            String emailInput = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
            if (emailInput.isBlank() || !emailInput.contains("@")) {
                throw new IllegalArgumentException("A valid Google email address is required");
            }
            verifiedEmail = emailInput;
            verifiedName = (request.getFullName() != null && !request.getFullName().isBlank())
                    ? request.getFullName().trim()
                    : emailInput.substring(0, emailInput.indexOf('@'));
            verifiedSub = (request.getGoogleSub() != null && !request.getGoogleSub().isBlank())
                    ? request.getGoogleSub().trim()
                    : "dev-google:" + emailInput;
        }

        if (verifiedName == null || verifiedName.isBlank()) {
            verifiedName = (request.getFullName() != null && !request.getFullName().isBlank())
                    ? request.getFullName().trim()
                    : verifiedEmail.substring(0, verifiedEmail.indexOf('@'));
        }

        String normalizedPhone = null;
        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isBlank()) {
            String candidate = PhoneUtils.normalizeTzPhone(request.getPhoneNumber());
            if (!candidate.isEmpty()) normalizedPhone = candidate;
        }

        RoleName requestedRole = resolveRoleName(request.getRole());
        final String finalSub = verifiedSub;
        final String finalEmail = verifiedEmail;
        final String finalName = verifiedName;

        Optional<User> existingOpt = Optional.empty();
        if (finalSub != null && !finalSub.isBlank()) {
            existingOpt = userRepository.findByGoogleSub(finalSub);
        }
        if (existingOpt.isEmpty()) {
            existingOpt = userRepository.findByEmail(finalEmail);
        }

        User user;
        if (existingOpt.isPresent()) {
            user = existingOpt.get();
            boolean changed = false;
            if ((user.getGoogleSub() == null || user.getGoogleSub().isBlank()) && finalSub != null && !finalSub.isBlank()) {
                user.setGoogleSub(finalSub);
                changed = true;
            }
            if ((user.getPhoneNumber() == null || user.getPhoneNumber().isBlank()) && normalizedPhone != null) {
                user.setPhoneNumber(normalizedPhone);
                changed = true;
            }
            boolean hasShopDetails = request.getShopName() != null && !request.getShopName().isBlank();
            if (requestedRole == RoleName.ROLE_BUSINESS_OWNER && hasShopDetails) {
                boolean alreadyOwner = user.getRoles().stream()
                        .anyMatch(r -> r.getName() == RoleName.ROLE_BUSINESS_OWNER);
                if (!alreadyOwner) {
                    Role ownerRole = roleRepository.findByName(RoleName.ROLE_BUSINESS_OWNER)
                            .orElseThrow(() -> new IllegalStateException("Role not found: ROLE_BUSINESS_OWNER"));
                    user.getRoles().add(ownerRole);
                    changed = true;
                }
            }
            if (changed) {
                user = userRepository.save(user);
            }
        } else {
            Role role = roleRepository.findByName(requestedRole)
                    .orElseThrow(() -> new IllegalStateException("Role not found: " + requestedRole));
            Set<Role> roles = new HashSet<>();
            roles.add(role);

            user = User.builder()
                    .email(finalEmail)
                    .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .fullName(finalName)
                    .phoneNumber(normalizedPhone)
                    .googleSub(finalSub)
                    .phoneVerified(false)
                    .active(true)
                    .roles(roles)
                    .build();
            user = userRepository.save(user);
        }

        if (requestedRole == RoleName.ROLE_BUSINESS_OWNER
                && request.getShopName() != null && !request.getShopName().isBlank()
                && businessRepository.findByOwnerId(user.getId()).isEmpty()) {
            String shopName = request.getShopName().trim();
            String areaStreet = (request.getAreaStreet() != null && !request.getAreaStreet().isBlank())
                    ? request.getAreaStreet().trim()
                    : "Dar es Salaam";
            String city = (request.getCity() != null && !request.getCity().isBlank())
                    ? request.getCity().trim()
                    : "Dar es Salaam";
            double lat = request.getLatitude() != null ? request.getLatitude() : -6.8182;
            double lng = request.getLongitude() != null ? request.getLongitude() : 39.2778;

            Business business = Business.builder()
                    .owner(user)
                    .name(shopName)
                    .phone(user.getPhoneNumber())
                    .email(user.getEmail())
                    .verificationStatus(VerificationStatus.UNVERIFIED)
                    .supportsDelivery(true)
                    .supportsPickup(true)
                    .latitude(lat)
                    .longitude(lng)
                    .address(areaStreet)
                    .street(areaStreet)
                    .city(city)
                    .country("Tanzania")
                    .rating(0.0)
                    .reviewCount(0)
                    .paidPhotoAllowance(0)
                    .shopViews(0)
                    .mapClicks(0)
                    .whatsappLeads(0)
                    .build();
            businessRepository.save(business);
        }

        return AuthResponse.builder()
                .token(tokenProvider.generateTokenForUser(user))
                .user(mapToUserDto(user))
                .build();
    }

    @Transactional
    public AuthResponse resetPasswordWithOtp(PasswordResetRequest request) {
        String normalizedPhone = PhoneUtils.normalizeTzPhone(request.getPhoneNumber());
        if (!PhoneUtils.isValidTzPhone(normalizedPhone)) {
            throw new IllegalArgumentException("Invalid phone number");
        }
        String code = request.getCode().trim();
        if (!code.matches("^[0-9]{6}$")) {
            throw new IllegalArgumentException("Enter the 6-digit verification code");
        }

        validateAndConsumeOtp(normalizedPhone, "RESET_PASSWORD", code);

        User user = findUserByPhone(normalizedPhone)
                .orElseThrow(() -> new IllegalArgumentException("No account found for this phone number"));
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPhoneVerified(true);
        user = userRepository.save(user);

        return AuthResponse.builder()
                .token(tokenProvider.generateTokenForUser(user))
                .user(mapToUserDto(user))
                .build();
    }

    private void validateAndConsumeOtp(String normalizedPhone, String purpose, String rawCode) {
        // TODO: RE-ENABLE BEFORE PRODUCTION
        if (devBypassAuthChecks) {
            otpCodeRepository
                .findTopByPhoneNumberAndPurposeAndConsumedFalseOrderByCreatedAtDesc(normalizedPhone, purpose)
                .ifPresent(otp -> {
                    otp.setConsumed(true);
                    otpCodeRepository.save(otp);
                });
            return;
        }

        AuthOtpCode otp = otpCodeRepository
                .findTopByPhoneNumberAndPurposeAndConsumedFalseOrderByCreatedAtDesc(normalizedPhone, purpose)
                .orElseThrow(() -> new IllegalArgumentException("No active code found. Please request a new code."));

        if (otp.getExpiresAt().isBefore(OffsetDateTime.now())) {
            otp.setConsumed(true);
            otpCodeRepository.save(otp);
            throw new IllegalArgumentException("Verification code has expired. Please request a new code.");
        }

        if (otp.getAttempts() >= OTP_MAX_ATTEMPTS) {
            otp.setConsumed(true);
            otpCodeRepository.save(otp);
            throw new IllegalArgumentException("Too many incorrect attempts. Please request a new code.");
        }

        if (!passwordEncoder.matches(rawCode, otp.getCodeHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpCodeRepository.save(otp);
            throw new IllegalArgumentException("Invalid verification code. Please check and try again.");
        }

        otp.setConsumed(true);
        otpCodeRepository.save(otp);
    }

    private Optional<User> findUserByIdentifier(String identifier) {
        Optional<User> byEmail = userRepository.findByEmail(identifier);
        if (byEmail.isPresent()) return byEmail;
        if (!identifier.contains("@")) {
            return findUserByPhone(PhoneUtils.normalizeTzPhone(identifier));
        }
        return Optional.empty();
    }

    private Optional<User> findUserByPhone(String normalizedPhone) {
        if (normalizedPhone == null || normalizedPhone.isBlank()) return Optional.empty();
        return userRepository.findByPhoneNumber(normalizedPhone)
                .or(() -> userRepository.findByEmail(PhoneUtils.toPhoneDerivedEmail(normalizedPhone)));
    }

    private RoleName resolveRoleName(String roleRaw) {
        if (roleRaw == null) return RoleName.ROLE_CUSTOMER;
        String upper = roleRaw.trim().toUpperCase();
        if ("BUSINESS_OWNER".equals(upper) || "OWNER".equals(upper) || "ROLE_BUSINESS_OWNER".equals(upper)) {
            return RoleName.ROLE_BUSINESS_OWNER;
        }
        return RoleName.ROLE_CUSTOMER;
    }

    public UserDto mapToUserDto(User user) {
        Set<String> roleNames = user.getRoles().stream()
                .map(r -> r.getName().name())
                .collect(Collectors.toSet());

        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .roles(roleNames)
                .build();
    }
}
