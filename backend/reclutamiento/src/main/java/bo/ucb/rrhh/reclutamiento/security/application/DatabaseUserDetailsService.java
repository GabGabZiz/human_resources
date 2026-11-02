package bo.ucb.rrhh.reclutamiento.security.application;

import bo.ucb.rrhh.reclutamiento.security.domain.AppUser;
import bo.ucb.rrhh.reclutamiento.security.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DatabaseUserDetailsService implements UserDetailsService {

    private final AppUserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));
        boolean enabled = Boolean.TRUE.equals(user.getStatus())
                && Boolean.TRUE.equals(user.getUserType().getStatus());
        return User.withUsername(user.getUsername())
                .password(user.getHashedPassword())
                .authorities("ROLE_" + user.getUserType().getName())
                .disabled(!enabled)
                .build();
    }
}
