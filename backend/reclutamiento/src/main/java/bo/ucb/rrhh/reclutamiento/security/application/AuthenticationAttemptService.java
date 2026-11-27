package bo.ucb.rrhh.reclutamiento.security.application;

import bo.ucb.rrhh.reclutamiento.security.domain.AppUser;
import bo.ucb.rrhh.reclutamiento.security.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthenticationAttemptService {

    private static final short MAX_ATTEMPTS = 5;

    private final AppUserRepository userRepository;

    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
        userRepository.findByUsernameIgnoreCase(event.getAuthentication().getName()).ifPresent(user -> {
            short attempts = (short) Math.min(Short.MAX_VALUE, user.getFailedAttempts() + 1);
            user.setFailedAttempts(attempts);
            if (attempts >= MAX_ATTEMPTS) {
                user.setStatus(false);
            }
            userRepository.saveAndFlush(user);
        });
    }

    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onSuccess(AuthenticationSuccessEvent event) {
        userRepository.findByUsernameIgnoreCase(event.getAuthentication().getName()).ifPresent(user -> {
            if (user.getFailedAttempts() != 0) {
                user.setFailedAttempts((short) 0);
                userRepository.saveAndFlush(user);
            }
        });
    }
}
