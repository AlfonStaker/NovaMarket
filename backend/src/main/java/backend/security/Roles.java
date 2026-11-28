package backend.security;

import java.text.Normalizer;
import java.util.Locale;

public final class Roles {

    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String EMPLEADO = "EMPLEADO";

    private Roles() {
    }

    /** Devuelve el rol normalizado o null si no es un rol conocido. */
    public static String normalizar(String rol) {
        if (rol == null) {
            return null;
        }

        String limpio = Normalizer
                .normalize(rol.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);

        if (limpio.equals(ADMINISTRADOR) || limpio.equals("ADMIN")) {
            return ADMINISTRADOR;
        }

        if (limpio.equals(EMPLEADO)) {
            return EMPLEADO;
        }

        return null;
    }
}
