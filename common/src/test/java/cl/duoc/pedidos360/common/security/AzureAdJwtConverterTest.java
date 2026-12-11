package cl.duoc.pedidos360.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.AbstractOAuth2TokenAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class AzureAdJwtConverterTest {

    private static Jwt jwt(Object roles) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("oid-123")
                .claim("preferred_username", "Ana@Pyme.cl")
                .claim("email", "Ana@Pyme.cl")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(600));
        if (roles != null) {
            builder.claim("roles", roles);
        }
        return builder.build();
    }

    @Test
    void mapsCognitoGroupsToSpringAuthorities() {
        Jwt cognito = Jwt.withTokenValue("token").header("alg", "RS256").subject("sub-1")
                .claim("preferred_username", "ana@pyme.cl").claim("cognito:groups", List.of("Auditor")).build();

        assertThat(AzureAdJwtConverter.create().convert(cognito).getAuthorities())
                .extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_Auditor");
    }

    @Test
    void mapsAzureAppRolesToSpringAuthorities() {
        var token = AzureAdJwtConverter.create().convert(jwt(List.of("Admin", "Operador")));

        assertThat(token.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_Admin", "ROLE_Operador");
        assertThat(token.getName()).isEqualTo("Ana@Pyme.cl");
    }

    @Test
    void tokenWithoutRolesHasNoAuthorities() {
        var token = AzureAdJwtConverter.create().convert(jwt(null));

        assertThat(token.getAuthorities()).isEmpty();
    }

    @Test
    void currentUserExposesNormalizedEmailAndPrimaryRole() {
        Jwt jwt = jwt(List.of("Cliente", "Operador"));
        var auth = (JwtAuthenticationToken) AzureAdJwtConverter.create().convert(jwt);

        CurrentUser user = CurrentUser.from(auth);

        assertThat(user.email()).isEqualTo("ana@pyme.cl");
        assertThat(user.primaryRole()).isEqualTo(Roles.OPERADOR);
        assertThat(user.isStaff()).isTrue();
        assertThat(user.hasRole(Roles.ADMIN)).isFalse();
    }

    @Test
    void onlyClienteIsNotStaff() {
        var auth = AzureAdJwtConverter.create().convert(jwt(List.of("Cliente")));

        assertThat(CurrentUser.from(auth).isStaff()).isFalse();
        assertThat(auth).isInstanceOf(AbstractOAuth2TokenAuthenticationToken.class);
    }
}
