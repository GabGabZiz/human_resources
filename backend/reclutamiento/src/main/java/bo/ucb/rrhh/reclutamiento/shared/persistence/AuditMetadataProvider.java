package bo.ucb.rrhh.reclutamiento.shared.persistence;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.security.Principal;
import java.util.Optional;

@Component
public class AuditMetadataProvider {

    public void applyTo(AuditableEntity entity) {
        ServletRequestAttributes attributes = Optional
                .ofNullable(RequestContextHolder.getRequestAttributes())
                .filter(ServletRequestAttributes.class::isInstance)
                .map(ServletRequestAttributes.class::cast)
                .orElse(null);

        if (attributes == null) {
            entity.setTxUser("system");
            entity.setTxHost("unknown");
            return;
        }

        HttpServletRequest request = attributes.getRequest();
        String username = Optional.ofNullable(request.getUserPrincipal())
                .map(Principal::getName)
                .filter(name -> !name.isBlank())
                .orElse("anonymous");

        entity.setTxUser(username);
        entity.setTxHost(request.getRemoteAddr());
    }
}
