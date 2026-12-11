package cl.duoc.pedidos360.common.security;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/** Datos del usuario autenticado extraídos del JWT de Azure AD. */
public record CurrentUser(String username, String email, List<String> roles) {

    public static CurrentUser from(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        String preferred = jwt.getClaimAsString("preferred_username");
        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) {
            email = preferred;
        }
        String username = preferred != null ? preferred : (email != null ? email : jwt.getSubject());
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .toList();
        return new CurrentUser(username, email == null ? null : email.toLowerCase(), roles);
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    /** Rol más alto del usuario, para registrarlo en auditoría. */
    public String primaryRole() {
        for (String r : List.of(Roles.ADMIN, Roles.OPERADOR, Roles.AUDITOR, Roles.CLIENTE)) {
            if (roles.contains(r)) {
                return r;
            }
        }
        return "SIN_ROL";
    }

    public boolean isStaff() {
        return hasRole(Roles.ADMIN) || hasRole(Roles.OPERADOR);
    }
}
