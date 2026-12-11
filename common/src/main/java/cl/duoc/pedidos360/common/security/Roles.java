package cl.duoc.pedidos360.common.security;

/** App Roles definidos en el App Registration "Pedidos360" de Azure AD (claim {@code roles}). */
public final class Roles {
    public static final String ADMIN = "Admin";
    public static final String OPERADOR = "Operador";
    public static final String CLIENTE = "Cliente";
    public static final String AUDITOR = "Auditor";

    private Roles() {
    }
}
