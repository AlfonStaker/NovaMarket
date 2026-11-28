package backend.service;

import backend.model.Compra;
import backend.model.Pago;
import backend.repository.CompraRepository;
import backend.repository.PagoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class PagoService {

    public record PagoRespuesta(
            Integer id,
            Integer compraId,
            String proveedorNombre,
            String productoNombre,
            String comprobante,
            BigDecimal monto,
            String metodo,
            String referencia,
            LocalDate fecha) {
    }

    private static final Set<String> METODOS = Set.of(
             "YAPE", "PLIN", "TARJETA");

    private final PagoRepository pagoRepository;
    private final CompraRepository compraRepository;

    public PagoService(
            PagoRepository pagoRepository,
            CompraRepository compraRepository) {
        this.pagoRepository = pagoRepository;
        this.compraRepository = compraRepository;
    }

    public List<PagoRespuesta> listar() {
        return pagoRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
                .map(this::aRespuesta)
                .toList();
    }

    @Transactional
    public PagoRespuesta crear(
            Integer compraId, BigDecimal monto, String metodo,
            String referencia, LocalDate fecha) {

        if (compraId == null) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "Selecciona la compra que vas a pagar");
        }

        Compra compra = compraRepository.findById(compraId)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.BAD_REQUEST, "La compra no existe"));

        BigDecimal montoLimpio = validarMonto(monto);
        String metodoLimpio = validarMetodo(metodo);
        String ref = limpiarReferencia(referencia);
        LocalDate fechaPago = resolverFecha(fecha, compra);

        BigDecimal saldo = compra.getTotal().subtract(pagadoDe(compraId));
        validarContraSaldo(montoLimpio, saldo);

        Pago guardado = pagoRepository.save(
                new Pago(null, compra, montoLimpio, metodoLimpio, ref, fechaPago));

        return aRespuesta(guardado);
    }

    @Transactional
    public PagoRespuesta actualizar(
            int id, BigDecimal monto, String metodo,
            String referencia, LocalDate fecha) {

        Pago pago = buscar(id);
        Compra compra = pago.getCompra();

        BigDecimal montoLimpio = validarMonto(monto);
        String metodoLimpio = validarMetodo(metodo);
        String ref = limpiarReferencia(referencia);
        LocalDate fechaPago = resolverFecha(fecha, compra);

        // Saldo disponible = total - pagos de la compra sin contar este pago
        BigDecimal pagadoSinEste = pagadoDe(compra.getId()).subtract(pago.getMonto());
        BigDecimal saldo = compra.getTotal().subtract(pagadoSinEste);
        validarContraSaldo(montoLimpio, saldo);

        pago.setMonto(montoLimpio);
        pago.setMetodo(metodoLimpio);
        pago.setReferencia(ref);
        pago.setFecha(fechaPago);

        return aRespuesta(pagoRepository.save(pago));
    }

    @Transactional
    public void eliminar(int id) {
        pagoRepository.delete(buscar(id));
    }

    // ---------------------- auxiliares ----------------------

    private Pago buscar(int id) {
        return pagoRepository.findById(id)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.NOT_FOUND, "El pago no existe"));
    }

    private BigDecimal pagadoDe(Integer compraId) {
        BigDecimal suma = pagoRepository.totalPagadoPorCompra(compraId);
        return suma == null ? BigDecimal.ZERO : suma;
    }

    private BigDecimal validarMonto(BigDecimal monto) {
        if (monto == null) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "Ingresa el monto del pago");
        }
        BigDecimal limpio = monto.setScale(2, RoundingMode.HALF_UP);
        if (limpio.signum() <= 0) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "El monto debe ser mayor a 0");
        }
        return limpio;
    }

    private void validarContraSaldo(BigDecimal monto, BigDecimal saldo) {
        if (saldo.signum() <= 0) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "La compra ya está pagada por completo");
        }
        if (monto.compareTo(saldo) > 0) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "El monto (S/ " + monto.toPlainString()
                            + ") supera el saldo pendiente (S/ " + saldo.toPlainString() + ")");
        }
    }

    private String validarMetodo(String metodo) {
        String limpio = metodo == null ? "" : metodo.trim().toUpperCase(Locale.ROOT);
        if (!METODOS.contains(limpio)) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "Elige un método de pago válido");
        }
        return limpio;
    }

    private String limpiarReferencia(String referencia) {
        if (referencia == null || referencia.isBlank()) {
            return null;
        }
        String limpia = referencia.trim();
        if (limpia.length() > 60) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "La referencia no puede superar los 60 caracteres");
        }
        return limpia;
    }

    private LocalDate resolverFecha(LocalDate fecha, Compra compra) {
        LocalDate hoy = LocalDate.now();
        LocalDate resultado = fecha == null ? hoy : fecha;

        if (resultado.isAfter(hoy)) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "La fecha del pago no puede ser futura");
        }
        if (resultado.isBefore(compra.getFecha())) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "La fecha del pago no puede ser anterior a la fecha de la compra ("
                            + compra.getFecha() + ")");
        }
        return resultado;
    }

    private PagoRespuesta aRespuesta(Pago p) {
        Compra c = p.getCompra();
        return new PagoRespuesta(
                p.getId(),
                c.getId(),
                c.getProveedor().getNombre(),
                c.getProducto().getNombre(),
                c.getComprobante(),
                p.getMonto(),
                p.getMetodo(),
                p.getReferencia(),
                p.getFecha());
    }
}
