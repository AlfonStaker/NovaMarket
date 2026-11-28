package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import backend.security.Roles;
import backend.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Autenticación", description = "Inicio de sesión, registro y datos del usuario autenticado")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Iniciar sesión",
            description = "Valida DNI y contraseña y devuelve un token JWT para usar en Authorize.")
    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody SolicitudLogin solicitud) {

        if (solicitud == null
                || solicitud.dni == null || solicitud.dni.isBlank()
                || solicitud.password == null || solicitud.password.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Debes ingresar DNI y contraseña");
        }

        return authService.login(solicitud.dni.trim(), solicitud.password)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body("DNI o contraseña incorrectos"));
    }

    @Operation(summary = "Registrar usuario",
            description = "Crea una cuenta nueva con el rol indicado (ADMINISTRADOR o EMPLEADO; por defecto EMPLEADO). Es público.")
    @SecurityRequirements
    @PostMapping("/registro")
    public ResponseEntity<?> registro(@RequestBody SolicitudRegistro solicitud) {

        if (solicitud == null || solicitud.nombre == null || solicitud.nombre.isBlank()) {
            return ResponseEntity.badRequest().body("Ingresa tu nombre completo");
        }

        if (solicitud.dni == null || !solicitud.dni.trim().matches("\\d{8}")) {
            return ResponseEntity.badRequest().body("El DNI debe tener 8 dígitos");
        }

        if (solicitud.password == null || solicitud.password.length() < 6) {
            return ResponseEntity.badRequest()
                    .body("La contraseña debe tener al menos 6 caracteres");
        }

        // Usa el rol elegido en el formulario; si no es valido, se asigna EMPLEADO por defecto
        String rol = Roles.normalizar(solicitud.rol);
        if (rol == null) {
            rol = Roles.EMPLEADO;
        }

        return authService
                .registrar(solicitud.nombre.trim(), solicitud.dni.trim(), solicitud.password, rol)
                .<ResponseEntity<?>>map(r -> ResponseEntity.status(HttpStatus.CREATED).body(r))
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.CONFLICT)
                        .body("Ya existe un usuario registrado con ese DNI"));
    }

    @Operation(summary = "Datos del usuario autenticado",
            description = "Devuelve el DNI, nombre y rol que vienen dentro del token.")
    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
        return Map.of(
                "dni", jwt.getSubject(),
                "nombre", String.valueOf(jwt.getClaimAsString("nombre")),
                "rol", String.valueOf(jwt.getClaimAsString("rol"))
        );
    }

    public static class SolicitudLogin {
        @Schema(description = "DNI del usuario", example = "71234567")
        public String dni;
        @Schema(description = "Contraseña", example = "mi_contraseña")
        public String password;
    }

    public static class SolicitudRegistro {
        @Schema(example = "Juan Pérez")
        public String nombre;
        @Schema(description = "8 dígitos", example = "71234567")
        public String dni;
        @Schema(description = "Mínimo 6 caracteres", example = "secreto123")
        public String password;
        @Schema(allowableValues = {"ADMINISTRADOR", "EMPLEADO"}, example = "EMPLEADO")
        public String rol;
    }
}