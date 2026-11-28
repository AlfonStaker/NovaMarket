package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Schema;

import backend.service.NegocioException;
import backend.service.PagoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Pagos", description = "Pagos a proveedores (solo ADMINISTRADOR)")
@RestController
@RequestMapping("/api/pagos")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @Operation(summary = "Listar pagos",
            description = "Solo ADMINISTRADOR.")
    @GetMapping
    public List<PagoService.PagoRespuesta> listar() {
        return pagoService.listar();
    }

    @Operation(summary = "Registrar pago",
            description = "No puede superar el saldo pendiente de la compra. Solo ADMINISTRADOR.")
    @PostMapping
    public ResponseEntity<PagoService.PagoRespuesta> crear(
            @RequestBody SolicitudPago s) {
        PagoService.PagoRespuesta creado = pagoService.crear(
                s.compraId, s.monto, s.metodo, s.referencia, s.fecha);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @Operation(summary = "Actualizar pago",
            description = "Solo ADMINISTRADOR.")
    @PutMapping("/{id}")
    public PagoService.PagoRespuesta actualizar(
            @PathVariable int id,
            @RequestBody SolicitudPago s) {
        return pagoService.actualizar(
                id, s.monto, s.metodo, s.referencia, s.fecha);
    }

    @Operation(summary = "Eliminar pago",
            description = "La compra vuelve a tener ese saldo pendiente. Solo ADMINISTRADOR.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        pagoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<String> manejarNegocio(NegocioException e) {
        return ResponseEntity.status(e.getEstado()).body(e.getMessage());
    }

    public static class SolicitudPago {
        @Schema(example = "1")
        public Integer compraId;
        @Schema(example = "100.00")
        public BigDecimal monto;
        @Schema(allowableValues = {"YAPE", "PLIN", "TARJETA"}, example = "YAPE")
        public String metodo;
        @Schema(description = "N.º de operación", example = "OP-001-01")
        public String referencia;
        @Schema(example = "2026-10-09")
        public LocalDate fecha;
    }
}