package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Schema;

import backend.service.UsuarioService;
import backend.service.UsuarioService.ReglaException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Usuarios", description = "Gestión de usuarios y roles (solo ADMINISTRADOR)")
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Operation(summary = "Listar usuarios",
            description = "Solo ADMINISTRADOR.")
    @GetMapping
    public List<UsuarioService.UsuarioRespuesta> listar(
            @AuthenticationPrincipal Jwt jwt) {
        return usuarioService.listar(jwt.getSubject());
    }

    @Operation(summary = "Crear usuario",
            description = "Solo ADMINISTRADOR.")
    @PostMapping
    public ResponseEntity<?> crear(
            @RequestBody SolicitudUsuario solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(
                    usuarioService.crear(
                            solicitud.nombre,
                            solicitud.dni,
                            solicitud.password,
                            solicitud.rol,
                            jwt.getSubject()));
        } catch (ReglaException e) {
            return ResponseEntity.status(e.getEstado()).body(e.getMessage());
        }
    }

    @Operation(summary = "Actualizar usuario",
            description = "Solo ADMINISTRADOR.")
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable int id,
            @RequestBody SolicitudUsuario solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        try {
            return ResponseEntity.ok(
                    usuarioService.actualizar(
                            id,
                            solicitud.nombre,
                            solicitud.dni,
                            solicitud.password,
                            solicitud.rol,
                            jwt.getSubject()));
        } catch (ReglaException e) {
            return ResponseEntity.status(e.getEstado()).body(e.getMessage());
        }
    }

    @Operation(summary = "Eliminar usuario",
            description = "No permite eliminarse a sí mismo. Solo ADMINISTRADOR.")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(
            @PathVariable int id,
            @AuthenticationPrincipal Jwt jwt) {
        try {
            usuarioService.eliminar(id, jwt.getSubject());
            return ResponseEntity.noContent().build();
        } catch (ReglaException e) {
            return ResponseEntity.status(e.getEstado()).body(e.getMessage());
        }
    }

    public static class SolicitudUsuario {
        @Schema(example = "Juan Pérez")
        public String nombre;
        @Schema(description = "8 dígitos", example = "12345678")
        public String dni;
        @Schema(description = "Mínimo 6 caracteres", example = "secreto123")
        public String password;
        @Schema(allowableValues = {"ADMINISTRADOR", "EMPLEADO"}, example = "EMPLEADO")
        public String rol;
    }
}