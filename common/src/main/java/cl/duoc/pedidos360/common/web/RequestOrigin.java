package cl.duoc.pedidos360.common.web;

import jakarta.servlet.http.HttpServletRequest;

/** Origen de la petición ("desde dónde") para auditoría; respeta X-Forwarded-For del API Gateway. */
public final class RequestOrigin {
    private RequestOrigin() {
    }

    public static String of(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
