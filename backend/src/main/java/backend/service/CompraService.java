package backend.service;

import backend.model.Compra;
import backend.model.Producto;
import backend.model.Proveedor;
import backend.repository.CompraRepository;
import backend.repository.PagoRepository;
import backend.repository.ProductoRepository;
import backend.repository.ProveedorRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CompraService {

    /** Lo que se envía al frontend (datos planos, con pagado/saldo/estado calculados). */
    public record CompraRespuesta(
            Integer id,
            Integer proveedorId,
            String proveedorNombre,
            Integer productoId,
            String productoNombre,
            Integer cantidad,
            BigDecimal costoUnitario,
            BigDecimal total,
            BigDecimal pagado,
            BigDecimal saldo,
            String estado,
            String comprobante,
            String observacion,
            LocalDate fecha) {
    }

    private static final int MAX_CANTIDAD = 100_000;
    private static final BigDecimal MAX_COSTO = new BigDecimal("999999.99");

    private final CompraRepository compraRepository;
    private final PagoRepository pagoRepository;
    private final ProveedorRepository proveedorRepository;
    private final ProductoRepository productoRepository;
    private final InventarioService inventarioService;

    public CompraService(
            CompraRepository compraRepository,
            PagoRepository pagoRepository,
            ProveedorRepository proveedorRepository,
            ProductoRepository productoRepository,
            InventarioService inventarioService) {
        this.compraRepository = compraRepository;
        this.pagoRepository = pagoRepository;
        this.proveedorRepository = proveedorRepository;
        this.productoRepository = productoRepository;
        this.inventarioService = inventarioService;
    }

    public List<CompraRespuesta> listar() {
        Map<Integer, BigDecimal> pagados = new HashMap<>();
        for (Object[] fila : pagoRepository.totalesPagados()) {
            pagados.put(
                    ((Number) fila[0]).intValue(),
                    new BigDecimal(fila[1].toString()));
        }

        return compraRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
                .map(c -> aRespuesta(c, pagados.get(c.getId())))
                .toList();
    }

    @Transactional
    public CompraRespuesta crear(
            Integer proveedorId, Integer productoId, Integer cantidad,
            BigDecimal costoUnitario, String comprobante, String observacion,
            LocalDate fecha) {

        Proveedor proveedor = buscarProveedor(proveedorId);

        if (productoId == null) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "Selecciona un producto");
        }
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.BAD_REQUEST, "El producto no existe"));

        if (cantidad == null || cantidad <= 0 || cantidad > MAX_CANTIDAD) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "La cantidad debe ser un número entero entre 1 y " + MAX_CANTIDAD);
        }

        if (costoUnitario == null) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "Ingresa el costo unitario");
        }
        BigDecimal costo = costoUnitario.setScale(2, RoundingMode.HALF_UP);
        if (costo.signum() <= 0 || costo.compareTo(MAX_COSTO) > 0) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "El costo unitario debe ser mayor a 0 y menor a S/ 1,000,000");
        }

        LocalDate fechaCompra = resolverFecha(fecha);
        BigDecimal total = costo
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);

        Compra guardada = compraRepository.save(new Compra(
                null,
                proveedor,
                producto,
                cantidad,
                costo,
                total,
                limpiarTexto(comprobante, 50, "El comprobante"),
                limpiarTexto(observacion, 255, "La observación"),
                fechaCompra));

        // Si no se indicó comprobante, se genera uno automático (F001-00012)
        if (guardada.getComprobante() == null || guardada.getComprobante().isBlank()) {
            guardada.setComprobante(String.format("F001-%05d", guardada.getId()));
            compraRepository.save(guardada);
        }

        // Sube el stock y deja el registro en Inventario (ENTRADA)
        var movimiento = inventarioService.registrarMovimiento(
                producto.getId(),
                "ENTRADA",
                cantidad,
                "Compra #" + guardada.getId() + " - " + proveedor.getNombre());

        if (movimiento == null) {
            throw new NegocioException(HttpStatus.CONFLICT,
                    "No se pudo actualizar el stock: el producto no tiene stock inicial registrado");
        }

        return aRespuesta(guardada, BigDecimal.ZERO);
    }

    /**
     * Solo se editan datos que no afectan stock ni saldos:
     * proveedor, comprobante, observación y fecha.
     */
    @Transactional
    public CompraRespuesta actualizar(
            int id, Integer proveedorId, String comprobante,
            String observacion, LocalDate fecha) {

        Compra compra = buscar(id);
        Proveedor proveedor = buscarProveedor(proveedorId);
        LocalDate fechaCompra = resolverFecha(fecha);

        if (pagoRepository.existsByCompraIdAndFechaBefore(id, fechaCompra)) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "La fecha de la compra no puede ser posterior a la de un pago ya registrado");
        }

        compra.setProveedor(proveedor);
        compra.setComprobante(limpiarTexto(comprobante, 50, "El comprobante"));
        compra.setObservacion(limpiarTexto(observacion, 255, "La observación"));
        compra.setFecha(fechaCompra);

        Compra guardada = compraRepository.save(compra);

        return aRespuesta(guardada, pagoRepository.totalPagadoPorCompra(id));
    }

    @Transactional
    public void eliminar(int id) {

        Compra compra = buscar(id);

        if (pagoRepository.existsByCompraId(id)) {
            throw new NegocioException(HttpStatus.CONFLICT,
                    "No se puede eliminar: la compra tiene pagos registrados. Elimina primero sus pagos");
        }

        // Revierte el stock que sumó la compra
        var movimiento = inventarioService.registrarMovimiento(
                compra.getProducto().getId(),
                "SALIDA",
                compra.getCantidad(),
                "Anulación de compra #" + id);

        if (movimiento == null) {
            throw new NegocioException(HttpStatus.CONFLICT,
                    "No se puede eliminar: el stock actual del producto es menor a la cantidad comprada");
        }

        compraRepository.delete(compra);
    }

    // ---------------------- auxiliares ----------------------

    public static String estadoDe(BigDecimal total, BigDecimal pagado) {
        if (pagado == null || pagado.signum() == 0) {
            return "PENDIENTE";
        }
        return pagado.compareTo(total) >= 0 ? "PAGADA" : "PARCIAL";
    }

    private CompraRespuesta aRespuesta(Compra c, BigDecimal pagadoBruto) {
        BigDecimal pagado = pagadoBruto == null ? BigDecimal.ZERO : pagadoBruto;
        BigDecimal saldo = c.getTotal().subtract(pagado).max(BigDecimal.ZERO);

        return new CompraRespuesta(
                c.getId(),
                c.getProveedor().getId(),
                c.getProveedor().getNombre(),
                c.getProducto().getId(),
                c.getProducto().getNombre(),
                c.getCantidad(),
                c.getCostoUnitario(),
                c.getTotal(),
                pagado,
                saldo,
                estadoDe(c.getTotal(), pagado),
                c.getComprobante(),
                c.getObservacion(),
                c.getFecha());
    }

    private Compra buscar(int id) {
        return compraRepository.findById(id)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.NOT_FOUND, "La compra no existe"));
    }

    private Proveedor buscarProveedor(Integer proveedorId) {
        if (proveedorId == null) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "Selecciona un proveedor");
        }
        return proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.BAD_REQUEST, "El proveedor no existe"));
    }

    private LocalDate resolverFecha(LocalDate fecha) {
        LocalDate hoy = LocalDate.now();
        if (fecha == null) {
            return hoy;
        }
        if (fecha.isAfter(hoy)) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "La fecha de la compra no puede ser futura");
        }
        return fecha;
    }

    private String limpiarTexto(String texto, int max, String campo) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpio = texto.trim();
        if (limpio.length() > max) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    campo + " no puede superar los " + max + " caracteres");
        }
        return limpio;
    }
}