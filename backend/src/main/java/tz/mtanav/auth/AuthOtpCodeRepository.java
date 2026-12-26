package tz.mtanav.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AuthOtpCodeRepository extends JpaRepository<AuthOtpCode, Long> {
    Optional<AuthOtpCode> findTopByPhoneNumberAndPurposeAndConsumedFalseOrderByCreatedAtDesc(
            String phoneNumber,
            String purpose
    );
}
