package cl.duoc.pedidos360.common.security;

import java.util.Collection;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

/**
 * Convierte el claim {@code roles} de un JWT de Azure AD (App Roles) en autoridades
 * {@code ROLE_<valor>} para usar {@code hasRole('Admin')} / {@code @PreAuthorize}.
 * Si el token es de Amazon Cognito, los roles vienen en {@code cognito:groups}.
 */
public final class AzureAdJwtConverter {
    private AzureAdJwtConverter() {
    }

    public static JwtAuthenticationConverter create() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new RolesClaimConverter());
        converter.setPrincipalClaimName("preferred_username");
        return converter;
    }

    static final class RolesClaimConverter implements Converter<Jwt, Collection<GrantedAuthority>> {
        @Override
        public Collection<GrantedAuthority> convert(Jwt jwt) {
            List<String> roles = jwt.getClaimAsStringList("roles");
            if (roles == null) {
                roles = jwt.getClaimAsStringList("cognito:groups"); // Amazon Cognito
            }
            if (roles == null) {
                return List.of();
            }
            return roles.stream()
                    .filter(r -> r != null && !r.isBlank())
                    .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r.trim()))
                    .toList();
        }
    }
}
