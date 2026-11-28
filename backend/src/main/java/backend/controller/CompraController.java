package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Schema;

import backend.service.CompraService;
import backend.service.NegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Compras", description = "Compras a proveedores (solo ADMINISTRADOR)")
@RestController
@RequestMapping("/api/compras")
public class CompraController {

    private final CompraService compraService;

    public CompraController(CompraService compraService) {
        this.compraService = compraService;
    }

    @Operation(summary = "Listar compras",
            description = "Incluye pagado, saldo y estado. Solo ADMINISTRADOR.")
    @GetMapping
    public List<CompraService.CompraRespuesta> listar() {
        return compraService.listar();
    }

    @Operation(summary = "Registrar compra",
            description = "Suma el stock y genera la entrada en Inventario. Si no envías comprobante se genera uno (F001-00012). Solo ADMINISTRADOR.")
    @PostMapping
    public ResponseEntity<CompraService.CompraRespuesta> crear(
            @RequestBody SolicitudCompra s) {
        CompraService.CompraRespuesta creada = compraService.crear(
                s.proveedorId, s.productoId, s.cantidad, s.costoUnitario,
                s.comprobante, s.observacion, s.fecha);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @Operation(summary = "Actualizar compra",
            description = "Solo cambia proveedor, comprobante, observación y fecha. Solo ADMINISTRADOR.")
    @PutMapping("/{id}")
    public CompraService.CompraRespuesta actualizar(
            @PathVariable int id,
            @RequestBody SolicitudCompra s) {
        return compraService.actualizar(
                id, s.proveedorId, s.comprobante, s.observacion, s.fecha);
    }

    @Operation(summary = "Eliminar compra",
            description = "Solo si no tiene pagos; descuenta el stock que sumó. Solo ADMINISTRADOR.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        compraService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<String> manejarNegocio(NegocioException e) {
        return ResponseEntity.status(e.getEstado()).body(e.getMessage());
    }

    public static class SolicitudCompra {
        @Schema(example = "1")
        public Integer proveedorId;
        @Schema(example = "1")
        public Integer productoId;
        @Schema(example = "10")
        public Integer cantidad;
        @Schema(example = "24.90")
        public BigDecimal costoUnitario;
        @Schema(description = "Opcional: si va vacío se genera automáticamente", example = "F001-00001")
        public String comprobante;
        @Schema(example = "Entrega parcial")
        public String observacion;
        @Schema(example = "2026-10-09")
        public LocalDate fecha;
    }
}