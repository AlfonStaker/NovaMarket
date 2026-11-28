package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import backend.model.Producto;
import backend.service.ProductoService;
import org.springframework.web.bind.annotation.*;

import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Map;

import java.util.List;

@Tag(name = "Productos", description = "Catálogo de productos y stock")
@RestController
@RequestMapping("/api/productos")
@CrossOrigin(origins = "http://localhost:4200")
public class ProductoController {

    private final ProductoService productoService;
    private final JdbcTemplate jdbcTemplate;

    public ProductoController(
            ProductoService productoService,
            JdbcTemplate jdbcTemplate) {
        this.productoService = productoService;
        this.jdbcTemplate = jdbcTemplate;
    }


    // LISTAR TODOS
    @Operation(summary = "Listar productos",
            description = "ADMINISTRADOR y EMPLEADO.")
    @GetMapping
    public List<Producto> listarProductos() {
        return productoService.listarProductos();
    }

    // BUSCAR POR ID
    @Operation(summary = "Buscar producto por id",
            description = "ADMINISTRADOR y EMPLEADO.")
    @GetMapping("/{id}")
    public Producto buscarProducto(@PathVariable int id) {
        return productoService.buscarPorId(id);
    }

    // REGISTRAR
    @Operation(summary = "Registrar producto",
            description = "Solo ADMINISTRADOR.")
    @PostMapping
    public Producto agregarProducto(@RequestBody Producto producto) {
        return productoService.agregarProducto(producto);
    }

    // ACTUALIZAR
    @Operation(summary = "Actualizar producto",
            description = "Solo ADMINISTRADOR.")
    @PutMapping("/{id}")
    public Producto actualizarProducto(
            @PathVariable int id,
            @RequestBody Producto producto) {

        return productoService.actualizarProducto(id, producto);
    }

    // ELIMINAR
    @Operation(summary = "Eliminar producto",
            description = "Solo ADMINISTRADOR.")
    @DeleteMapping("/{id}")
    public boolean eliminarProducto(@PathVariable int id) {
        return productoService.eliminarProducto(id);
    }

    

    @Operation(summary = "Diagnóstico de la base de datos",
            description = "Muestra base, servidor, puerto y total de productos. Solo ADMINISTRADOR.")
    @GetMapping("/diagnostico")
    public Map<String, Object> diagnosticarBaseDatos() {
        return jdbcTemplate.queryForMap("""
            SELECT
                DATABASE() AS baseDatos,
                @@hostname AS servidor,
                @@port AS puerto,
                (SELECT COUNT(*) FROM producto) AS totalProductos
            """);
    }
    
    // BUSCAR PRODUCTOS CON STOCK BAJO MEDIANTE JPQL
    @Operation(summary = "Productos con stock bajo",
            description = "Consulta JPQL: devuelve los productos con stock menor al límite indicado. ADMINISTRADOR y EMPLEADO.")
    @GetMapping("/stock-bajo/{limite}")
    public List<Producto> buscarProductosConStockBajo(
            @PathVariable Integer limite) {
        return productoService.buscarProductosConStockBajo(limite);
    }

}