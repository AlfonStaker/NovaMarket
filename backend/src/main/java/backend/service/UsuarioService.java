package backend.service;

import backend.model.Usuario;
import backend.repository.UsuarioRepository;
import backend.security.Roles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    /** Lo que se envía al frontend (nunca incluye la contraseña). */
    public record UsuarioRespuesta(
            Integer id,
            String nombre,
            String dni,
            String rol,
            boolean actual) {
    }

    /** Error de regla de negocio con el código HTTP que corresponde. */
    public static class ReglaException extends RuntimeException {

        private final HttpStatus estado;

        public ReglaException(HttpStatus estado, String mensaje) {
            super(mensaje);
            this.estado = estado;
        }

        public HttpStatus getEstado() {
            return estado;
        }
    }

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioRespuesta> listar(String dniActual) {
        return usuarioRepository.findAll(Sort.by("id")).stream()
                .map(u -> aRespuesta(u, dniActual))
                .toList();
    }

    @Transactional
    public UsuarioRespuesta crear(
            String nombre, String dni, String password, String rol,
            String dniActual) {

        String nombreLimpio = validarNombre(nombre);
        String dniLimpio = validarDni(dni);
        String rolNormalizado = validarRol(rol);

        if (password == null || password.length() < 6) {
            throw new ReglaException(HttpStatus.BAD_REQUEST,
                    "La contraseña debe tener al menos 6 caracteres");
        }

        if (usuarioRepository.findByDni(dniLimpio).isPresent()) {
            throw new ReglaException(HttpStatus.CONFLICT,
                    "Ya existe un usuario registrado con ese DNI");
        }

        Usuario guardado = usuarioRepository.save(new Usuario(
                null,
                nombreLimpio,
                dniLimpio,
                passwordEncoder.encode(password),
                rolNormalizado));

        return aRespuesta(guardado, dniActual);
    }

    @Transactional
    public UsuarioRespuesta actualizar(
            int id, String nombre, String dni, String password, String rol,
            String dniActual) {

        Usuario usuario = buscar(id);

        String nombreLimpio = validarNombre(nombre);
        String dniLimpio = validarDni(dni);
        String rolNormalizado = validarRol(rol);

        boolean esElMismo = esUsuarioActual(usuario, dniActual);

        if (esElMismo && !dniLimpio.equals(usuario.getDni())) {
            throw new ReglaException(HttpStatus.BAD_REQUEST,
                    "No puedes cambiar tu propio DNI. Pídeselo a otro administrador");
        }

        if (esElMismo && !Roles.ADMINISTRADOR.equals(rolNormalizado)) {
            throw new ReglaException(HttpStatus.BAD_REQUEST,
                    "No puedes quitarte a ti mismo el rol de administrador");
        }

        Optional<Usuario> otro = usuarioRepository.findByDni(dniLimpio);
        if (otro.isPresent() && !otro.get().getId().equals(id)) {
            throw new ReglaException(HttpStatus.CONFLICT,
                    "Ya existe otro usuario registrado con ese DNI");
        }

        usuario.setNombre(nombreLimpio);
        usuario.setDni(dniLimpio);
        usuario.setRol(rolNormalizado);

        // La contraseña es opcional al editar: vacía = no se cambia
        if (password != null && !password.isBlank()) {
            if (password.length() < 6) {
                throw new ReglaException(HttpStatus.BAD_REQUEST,
                        "La contraseña debe tener al menos 6 caracteres");
            }
            usuario.setPassword(passwordEncoder.encode(password));
        }

        return aRespuesta(usuarioRepository.save(usuario), dniActual);
    }

    @Transactional
    public void eliminar(int id, String dniActual) {

        Usuario usuario = buscar(id);

        if (esUsuarioActual(usuario, dniActual)) {
            throw new ReglaException(HttpStatus.BAD_REQUEST,
                    "No puedes eliminar tu propio usuario");
        }

        try {
            usuarioRepository.delete(usuario);
            usuarioRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ReglaException(HttpStatus.CONFLICT,
                    "No se puede eliminar: el usuario tiene ventas o movimientos asociados");
        }
    }

    // ---------------------- auxiliares ----------------------

    private Usuario buscar(int id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ReglaException(
                        HttpStatus.NOT_FOUND, "El usuario no existe"));
    }

    private boolean esUsuarioActual(Usuario usuario, String dniActual) {
        return usuario.getDni() != null && usuario.getDni().equals(dniActual);
    }

    private String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaException(HttpStatus.BAD_REQUEST,
                    "Ingresa el nombre completo");
        }
        String limpio = nombre.trim();
        if (limpio.length() > 100) {
            throw new ReglaException(HttpStatus.BAD_REQUEST,
                    "El nombre no puede superar los 100 caracteres");
        }
        return limpio;
    }

    private String validarDni(String dni) {
        if (dni == null || !dni.trim().matches("\\d{8}")) {
            throw new ReglaException(HttpStatus.BAD_REQUEST,
                    "El DNI debe tener 8 dígitos");
        }
        return dni.trim();
    }

    private String validarRol(String rol) {
        String normalizado = Roles.normalizar(rol);
        if (normalizado == null) {
            throw new ReglaException(HttpStatus.BAD_REQUEST,
                    "Elige un rol válido: ADMINISTRADOR o EMPLEADO");
        }
        return normalizado;
    }

    private UsuarioRespuesta aRespuesta(Usuario u, String dniActual) {
        String rol = Roles.normalizar(u.getRol());
        return new UsuarioRespuesta(
                u.getId(),
                u.getNombre(),
                u.getDni(),
                rol != null ? rol : u.getRol(),
                esUsuarioActual(u, dniActual));
    }
}