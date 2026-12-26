package tz.mtanav.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.auth.PhoneUtils;
import tz.mtanav.user.UserRepository;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        if (identifier == null || identifier.isBlank()) {
            throw new UsernameNotFoundException("User identifier is required");
        }
        String trimmed = identifier.trim();
        var userOpt = userRepository.findByEmail(trimmed);
        if (userOpt.isEmpty() && !trimmed.contains("@")) {
            String normalized = PhoneUtils.normalizeTzPhone(trimmed);
            if (!normalized.isEmpty()) {
                userOpt = userRepository.findByPhoneNumber(normalized)
                        .or(() -> userRepository.findByEmail(PhoneUtils.toPhoneDerivedEmail(normalized)));
            }
        }
        var user = userOpt.orElseThrow(() -> new UsernameNotFoundException("User not found: " + trimmed));
        return UserPrincipal.create(user);
    }
}
