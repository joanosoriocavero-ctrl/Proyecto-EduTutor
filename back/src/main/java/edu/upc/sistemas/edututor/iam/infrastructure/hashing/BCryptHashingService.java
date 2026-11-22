package edu.upc.sistemas.edututor.iam.infrastructure.hashing;

import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.HashingService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class BCryptHashingService implements HashingService {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    public PasswordEncoder passwordEncoder() {
        return encoder;
    }

    @Override
    public String encode(CharSequence rawPassword) {
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        return encoder.matches(rawPassword, encodedPassword);
    }
}
