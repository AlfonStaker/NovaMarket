package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Schema;

import backend.model.Venta;
import backend.service.NegocioException;
import backend.service.VentaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Ventas", description = "Registro de ventas (descuenta stock)")
@RestController
@RequestMapping("/api/ventas")
@CrossOrigin(origins = "http://localhost:4200")
public class VentaController {

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @Operation(summary = "Listar ventas",
            description = "ADMINISTRADOR y EMPLEADO.")
    @GetMapping
    public List<Venta> listarVentas() {
        return ventaService.listarVentas();
    }

    @Operation(summary = "Registrar venta",
            description = "Calcula el total y descuenta el stock. ADMINISTRADOR y EMPLEADO.")
    @PostMapping
    public ResponseEntity<?> registrarVenta(
            @RequestBody SolicitudVenta solicitud) {

        String error = validar(solicitud);
        if (error != null) {
            return ResponseEntity.badRequest().body(error);
        }

        Venta resultado = ventaService.registrarVenta(
                solicitud.productoId,
                solicitud.cantidad,
                solicitud.cliente
        );

        if (resultado == null) {
            return ResponseEntity.badRequest()
                    .body("No se pudo registrar la venta: producto no existe o el stock es insuficiente");
        }

        return ResponseEntity.ok(resultado);
    }

    @Operation(summary = "Actualizar venta",
            description = "Recalcula total y stock. Solo ADMINISTRADOR.")
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizarVenta(
            @PathVariable int id,
            @RequestBody SolicitudVenta solicitud) {

        String error = validar(solicitud);
        if (error != null) {
            return ResponseEntity.badRequest().body(error);
        }

        Venta resultado = ventaService.actualizarVenta(
                id,
                solicitud.productoId,
                solicitud.cantidad,
                solicitud.cliente
        );

        return ResponseEntity.ok(resultado);
    }

    @Operation(summary = "Eliminar venta",
            description = "Devuelve las unidades al stock. Solo ADMINISTRADOR.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarVenta(@PathVariable int id) {
        ventaService.eliminarVenta(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<String> manejarNegocio(NegocioException e) {
        return ResponseEntity.status(e.getEstado()).body(e.getMessage());
    }

    private String validar(SolicitudVenta solicitud) {

        if (solicitud.productoId == null) {
            return "Debes seleccionar un producto";
        }

        if (solicitud.cantidad == null || solicitud.cantidad <= 0) {
            return "La cantidad debe ser un número válido mayor a 0";
        }

        if (solicitud.cliente == null || solicitud.cliente.isBlank()) {
            return "Debes indicar el nombre del cliente";
        }

        return null;
    }

    public static class SolicitudVenta {
        @Schema(example = "1")
        public Integer productoId;
        @Schema(example = "2")
        public Integer cantidad;
        @Schema(example = "María Quispe")
        public String cliente;
    }
}