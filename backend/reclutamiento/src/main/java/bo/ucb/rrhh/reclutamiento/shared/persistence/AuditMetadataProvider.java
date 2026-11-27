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
        entity.setTxUser(currentUsername());
        entity.setTxHost(currentHost());
    }

    public String currentUsername() {
        ServletRequestAttributes attributes = Optional
                .ofNullable(RequestContextHolder.getRequestAttributes())
                .filter(ServletRequestAttributes.class::isInstance)
                .map(ServletRequestAttributes.class::cast)
                .orElse(null);

        if (attributes == null) {
            return "system";
        }

        HttpServletRequest request = attributes.getRequest();
        return Optional.ofNullable(request.getUserPrincipal())
                .map(Principal::getName)
                .filter(name -> !name.isBlank())
                .orElse("anonymous");
    }

    public String currentHost() {
        return Optional.ofNullable(RequestContextHolder.getRequestAttributes())
                .filter(ServletRequestAttributes.class::isInstance)
                .map(ServletRequestAttributes.class::cast)
                .map(ServletRequestAttributes::getRequest)
                .map(HttpServletRequest::getRemoteAddr)
                .orElse("unknown");
    }
}
