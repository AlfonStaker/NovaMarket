package backend.config;

import backend.model.Categoria;
import backend.model.MovimientoInventario;
import backend.model.Producto;
import backend.model.Proveedor;
import backend.model.Usuario;
import backend.model.Venta;
import backend.repository.CategoriaRepository;
import backend.repository.MovimientoInventarioRepository;
import backend.repository.ProductoRepository;
import backend.repository.ProveedorRepository;
import backend.repository.UsuarioRepository;
import backend.repository.VentaRepository;
import backend.security.Roles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.context.annotation.Profile;
import java.time.LocalDate;

@Component
@Profile("dev")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProveedorRepository proveedorRepository;
    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final VentaRepository ventaRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UsuarioRepository usuarioRepository,
            CategoriaRepository categoriaRepository,
            ProveedorRepository proveedorRepository,
            ProductoRepository productoRepository,
            MovimientoInventarioRepository movimientoRepository,
            VentaRepository ventaRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.proveedorRepository = proveedorRepository;
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        this.ventaRepository = ventaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        sembrarUsuarios();
        sembrarDatosDeEjemplo();
    }

    // ------------------------------------------------------------------
    // USUARIOS
    // ------------------------------------------------------------------
    private void sembrarUsuarios() {
        if (usuarioRepository.count() > 0) {
            return;
        }

        crearUsuario("Administrador", "11111111", "admin123", Roles.ADMINISTRADOR);
        crearUsuario("Empleado", "22222222", "empleado123", Roles.EMPLEADO);

        log.info("Usuarios de prueba creados -> ADMINISTRADOR: 11111111 / admin123 | "
                + "EMPLEADO: 22222222 / empleado123");
    }

    private void crearUsuario(String nombre, String dni, String password, String rol) {
        usuarioRepository.save(new Usuario(
                null, nombre, dni, passwordEncoder.encode(password), rol));
    }

    // ------------------------------------------------------------------
    // DATOS DE EJEMPLO: 5 categorias, 5 proveedores, 5 productos,
    // 5 movimientos de inventario y 5 ventas.
    // Solo se cargan si TODAS esas tablas estan vacias, para no duplicar
    // ni mezclarse con datos reales.
    // ------------------------------------------------------------------
    private void sembrarDatosDeEjemplo() {
        boolean hayDatos = categoriaRepository.count() > 0
                || proveedorRepository.count() > 0
                || productoRepository.count() > 0
                || movimientoRepository.count() > 0
                || ventaRepository.count() > 0;

        if (hayDatos) {
            return;
        }

        Usuario admin = usuarioRepository.findByDni("11111111").orElse(null);
        Usuario empleado = usuarioRepository.findByDni("22222222").orElse(null);

        // ---- Categorias (5) ----
        Categoria abarrotes = categoriaRepository.save(new Categoria(
                null, "Abarrotes", "Productos de primera necesidad y despensa"));
        Categoria lacteos = categoriaRepository.save(new Categoria(
                null, "Lácteos", "Leche, yogures y derivados"));
        Categoria bebidas = categoriaRepository.save(new Categoria(
                null, "Bebidas", "Gaseosas, aguas y jugos"));
        Categoria limpieza = categoriaRepository.save(new Categoria(
                null, "Limpieza", "Detergentes y artículos de aseo del hogar"));
        Categoria snacks = categoriaRepository.save(new Categoria(
                null, "Snacks", "Piqueos y golosinas"));

        // ---- Proveedores (5) ----
        Proveedor provAbarrotes = proveedorRepository.save(new Proveedor(
                null, "Distribuidora Costeña del Sur S.A.C.", "Luis Fernández",
                "987654321", "ventas@costena.example.com"));
        Proveedor provLacteos = proveedorRepository.save(new Proveedor(
                null, "Lácteos Andinos S.A.C.", "Carmen Ríos",
                "986543210", "pedidos@lacteosandinos.example.com"));
        Proveedor provBebidas = proveedorRepository.save(new Proveedor(
                null, "Bebidas del Pacífico S.A.C.", "Jorge Salazar",
                "985432109", "comercial@bebidaspacifico.example.com"));
        Proveedor provLimpieza = proveedorRepository.save(new Proveedor(
                null, "Limpieza Total Perú S.A.C.", "Patricia Vega",
                "984321098", "contacto@limpiezatotal.example.com"));
        Proveedor provSnacks = proveedorRepository.save(new Proveedor(
                null, "Snacks y Más Distribuciones E.I.R.L.", "Miguel Torres",
                "983210987", "ventas@snacksymas.example.com"));

        // ---- Productos (5) ----
        // El stock es el valor FINAL, ya considerando los movimientos y ventas
        // de abajo. Stock inicial -> final:
        //   Arroz       20 + 50 (entrada) - 5  (venta)             = 65
        //   Leche       10 + 10 (entrada) - 12 (venta)             = 8   (stock bajo)
        //   Inca Kola   30 + 24 (entrada) - 10 (venta)             = 44
        //   Detergente  12 - 2  (salida)  - 4  (venta)             = 6   (stock bajo)
        //   Papas       50 - 5  (salida)  - 8  (venta)             = 37
        Producto arroz = productoRepository.save(new Producto(
                null, "Arroz Costeño 5kg", 24.90, 65, abarrotes, provAbarrotes));
        Producto leche = productoRepository.save(new Producto(
                null, "Leche Entera 1L", 4.50, 8, lacteos, provLacteos));
        Producto incaKola = productoRepository.save(new Producto(
                null, "Gaseosa Inca Kola 2L", 9.50, 44, bebidas, provBebidas));
        Producto detergente = productoRepository.save(new Producto(
                null, "Detergente en polvo 1kg", 16.90, 6, limpieza, provLimpieza));
        Producto papas = productoRepository.save(new Producto(
                null, "Papas fritas clásicas 150g", 7.50, 37, snacks, provSnacks));

        LocalDate hoy = LocalDate.now();

        // ---- Movimientos de inventario (5) ----
        movimientoRepository.save(new MovimientoInventario(
                null, arroz, "ENTRADA", 50,
                "Reposición de stock a proveedor", hoy.minusDays(9), admin));
        movimientoRepository.save(new MovimientoInventario(
                null, leche, "ENTRADA", 10,
                "Reposición semanal de lácteos", hoy.minusDays(7), admin));
        movimientoRepository.save(new MovimientoInventario(
                null, incaKola, "ENTRADA", 24,
                "Compra de bebidas para la semana", hoy.minusDays(6), admin));
        movimientoRepository.save(new MovimientoInventario(
                null, detergente, "SALIDA", 2,
                "Producto dañado en almacén", hoy.minusDays(4), empleado));
        movimientoRepository.save(new MovimientoInventario(
                null, papas, "SALIDA", 5,
                "Producto vencido", hoy.minusDays(3), empleado));

        // ---- Ventas (5) ----
        ventaRepository.save(new Venta(
                null, arroz, 5, 24.90, 124.50,
                "María Quispe", hoy.minusDays(5), empleado));
        ventaRepository.save(new Venta(
                null, leche, 12, 4.50, 54.00,
                "Juan Pérez", hoy.minusDays(4), empleado));
        ventaRepository.save(new Venta(
                null, incaKola, 10, 9.50, 95.00,
                "Bodega Don Lucho", hoy.minusDays(3), empleado));
        ventaRepository.save(new Venta(
                null, detergente, 4, 16.90, 67.60,
                "Rosa Huamán", hoy.minusDays(2), empleado));
        ventaRepository.save(new Venta(
                null, papas, 8, 7.50, 60.00,
                "Carlos Ramírez", hoy.minusDays(1), empleado));

        log.info("Datos de ejemplo cargados: 5 categorías, 5 proveedores, "
                + "5 productos, 5 movimientos de inventario y 5 ventas.");
    }
}