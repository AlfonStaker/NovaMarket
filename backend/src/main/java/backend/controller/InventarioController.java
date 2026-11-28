package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Schema;

import backend.model.MovimientoInventario;
import backend.service.InventarioService;
import backend.service.NegocioException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Inventario", description = "Entradas y salidas de stock")
@RestController
@RequestMapping("/api/inventario")
@CrossOrigin(origins = "http://localhost:4200")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @Operation(summary = "Listar movimientos",
            description = "ADMINISTRADOR y EMPLEADO.")
    @GetMapping
    public List<MovimientoInventario> listarMovimientos() {
        return inventarioService.listarMovimientos();
    }

    @Operation(summary = "Registrar movimiento",
            description = "ENTRADA suma stock y SALIDA lo resta. ADMINISTRADOR y EMPLEADO.")
    @PostMapping
    public ResponseEntity<?> registrarMovimiento(
            @RequestBody SolicitudMovimiento solicitud) {

        String error = validar(solicitud);
        if (error != null) {
            return ResponseEntity.badRequest().body(error);
        }

        MovimientoInventario resultado =
                inventarioService.registrarMovimiento(
                        solicitud.productoId,
                        solicitud.tipo,
                        solicitud.cantidad,
                        solicitud.motivo
                );

        if (resultado == null) {
            return ResponseEntity.badRequest()
                    .body("No se pudo registrar el movimiento: producto no existe o el stock es insuficiente");
        }

        return ResponseEntity.ok(resultado);
    }

    @Operation(summary = "Actualizar movimiento",
            description = "Recalcula el stock. Solo ADMINISTRADOR.")
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizarMovimiento(
            @PathVariable int id,
            @RequestBody SolicitudMovimiento solicitud) {

        String error = validar(solicitud);
        if (error != null) {
            return ResponseEntity.badRequest().body(error);
        }

        MovimientoInventario resultado =
                inventarioService.actualizarMovimiento(
                        id,
                        solicitud.productoId,
                        solicitud.tipo,
                        solicitud.cantidad,
                        solicitud.motivo
                );

        return ResponseEntity.ok(resultado);
    }

    @Operation(summary = "Eliminar movimiento",
            description = "Revierte su efecto en el stock. Solo ADMINISTRADOR.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarMovimiento(@PathVariable int id) {
        inventarioService.eliminarMovimiento(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<String> manejarNegocio(NegocioException e) {
        return ResponseEntity.status(e.getEstado()).body(e.getMessage());
    }

    private String validar(SolicitudMovimiento solicitud) {

        if (solicitud.productoId == null) {
            return "Debes seleccionar un producto";
        }

        if (solicitud.cantidad == null || solicitud.cantidad <= 0) {
            return "La cantidad debe ser un número válido mayor a 0";
        }

        if (solicitud.tipo == null || solicitud.tipo.isBlank()) {
            return "Debes indicar el tipo de movimiento";
        }

        if (solicitud.motivo == null || solicitud.motivo.isBlank()) {
            return "Debes indicar el motivo del movimiento";
        }

        return null;
    }

    public static class SolicitudMovimiento {
        @Schema(example = "1")
        public Integer productoId;
        @Schema(allowableValues = {"ENTRADA", "SALIDA"}, example = "ENTRADA")
        public String tipo;
        @Schema(example = "10")
        public Integer cantidad;
        @Schema(example = "Reposición de stock")
        public String motivo;
    }
}