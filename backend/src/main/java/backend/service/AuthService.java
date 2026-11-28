package backend.service;

import backend.model.Usuario;
import backend.repository.UsuarioRepository;
import backend.security.JwtService;
import backend.security.Roles;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;

@Service
public class AuthService {

    public record LoginRespuesta(
            String token,
            String tipo,
            long expiraEn,
            String nombre,
            String dni,
            String rol) {
    }

    public record RegistroRespuesta(
            String nombre,
            String dni,
            String rol) {
    }

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public Optional<LoginRespuesta> login(String dni, String password) {

        Optional<Usuario> encontrado = usuarioRepository.findByDni(dni);

        if (encontrado.isEmpty() || !passwordValida(encontrado.get(), password)) {
            return Optional.empty();
        }

        Usuario usuario = encontrado.get();
        String rol = Roles.normalizar(usuario.getRol());

        if (rol == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene un rol valido asignado");
        }

        JwtService.TokenEmitido token = jwtService.generarToken(usuario, rol);

        return Optional.of(new LoginRespuesta(
                token.valor(),
                "Bearer",
                token.expiraEn(),
                usuario.getNombre(),
                usuario.getDni(),
                rol));
    }

    /** Crea un usuario nuevo. Devuelve vacío si el DNI ya está registrado. */
    public Optional<RegistroRespuesta> registrar(
            String nombre, String dni, String password, String rol) {

        if (usuarioRepository.findByDni(dni).isPresent()) {
            return Optional.empty();
        }

        Usuario nuevo = usuarioRepository.save(new Usuario(
                null, nombre, dni, passwordEncoder.encode(password), rol));

        return Optional.of(new RegistroRespuesta(
                nuevo.getNombre(), nuevo.getDni(), nuevo.getRol()));
    }

    private boolean passwordValida(Usuario usuario, String passwordIngresada) {
        String guardada = usuario.getPassword();

        if (guardada == null || passwordIngresada == null) {
            return false;
        }

        if (guardada.startsWith("$2")) {
            return passwordEncoder.matches(passwordIngresada, guardada);
        }

        boolean coincide = MessageDigest.isEqual(
                guardada.getBytes(StandardCharsets.UTF_8),
                passwordIngresada.getBytes(StandardCharsets.UTF_8));

        if (coincide) {
            usuario.setPassword(passwordEncoder.encode(passwordIngresada));
            usuarioRepository.save(usuario);
        }

        return coincide;
    }
}