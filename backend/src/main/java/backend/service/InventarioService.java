package backend.service;

import backend.model.MovimientoInventario;
import backend.model.Producto;
import backend.repository.MovimientoInventarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class InventarioService {

    private final MovimientoInventarioRepository movimientoRepository;
    private final ProductoService productoService;

    public InventarioService(
            MovimientoInventarioRepository movimientoRepository,
            ProductoService productoService) {
        this.movimientoRepository = movimientoRepository;
        this.productoService = productoService;
    }

    public List<MovimientoInventario> listarMovimientos() {
        return movimientoRepository.findAll();
    }

    @Transactional
    public MovimientoInventario registrarMovimiento(
            int productoId,
            String tipo,
            int cantidad,
            String motivo) {

        if (cantidad <= 0 || tipo == null || motivo == null
                || motivo.isBlank()) {
            return null;
        }

        String tipoNormalizado = tipo.trim().toUpperCase(Locale.ROOT);

        if (!tipoNormalizado.equals("ENTRADA")
                && !tipoNormalizado.equals("SALIDA")) {
            return null;
        }

        Producto producto = productoService.buscarPorId(productoId);

        if (producto == null || producto.getStock() == null) {
            return null;
        }

        boolean esSalida = tipoNormalizado.equals("SALIDA");

        if (esSalida && producto.getStock() < cantidad) {
            return null;
        }

        int ajuste = esSalida ? -cantidad : cantidad;

        productoService.ajustarStock(productoId, ajuste);

        MovimientoInventario movimiento = new MovimientoInventario(
                null,
                producto,
                tipoNormalizado,
                cantidad,
                motivo.trim(),
                LocalDate.now(),
                null
        );

        return movimientoRepository.save(movimiento);
    }

    /**
     * Edita un movimiento: revierte su efecto anterior sobre el stock y aplica el nuevo.
     * Se rechaza si el stock de algún producto quedaría negativo.
     */
    @Transactional
    public MovimientoInventario actualizarMovimiento(
            int id,
            int productoId,
            String tipo,
            int cantidad,
            String motivo) {

        MovimientoInventario movimiento = buscar(id);
        validarEditable(movimiento);

        if (cantidad <= 0) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "La cantidad debe ser un número válido mayor a 0");
        }

        if (motivo == null || motivo.isBlank()) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "Debes indicar el motivo del movimiento");
        }

        String tipoNormalizado = tipo == null ? "" : tipo.trim().toUpperCase(Locale.ROOT);

        if (!tipoNormalizado.equals("ENTRADA") && !tipoNormalizado.equals("SALIDA")) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "El tipo debe ser ENTRADA o SALIDA");
        }

        Producto nuevo = productoService.buscarPorId(productoId);

        if (nuevo == null || nuevo.getStock() == null) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "El producto no existe o no tiene stock registrado");
        }

        Producto anterior = movimiento.getProducto();
        int efectoAnterior = efecto(movimiento.getTipo(), movimiento.getCantidad());
        int efectoNuevo = efecto(tipoNormalizado, cantidad);

        boolean mismoProducto = anterior != null && anterior.getId().equals(productoId);

        if (mismoProducto) {
            int resultante = nuevo.getStock() - efectoAnterior + efectoNuevo;

            if (resultante < 0) {
                throw stockNegativo(nuevo, resultante);
            }

            int ajuste = efectoNuevo - efectoAnterior;
            if (ajuste != 0) {
                productoService.ajustarStock(productoId, ajuste);
            }
        } else {
            if (anterior != null) {
                if (anterior.getStock() == null) {
                    throw new NegocioException(HttpStatus.CONFLICT,
                            "El producto original no tiene stock registrado");
                }

                int restante = anterior.getStock() - efectoAnterior;
                if (restante < 0) {
                    throw stockNegativo(anterior, restante);
                }
            }

            int resultanteNuevo = nuevo.getStock() + efectoNuevo;
            if (resultanteNuevo < 0) {
                throw stockNegativo(nuevo, resultanteNuevo);
            }

            if (anterior != null) {
                productoService.ajustarStock(anterior.getId(), -efectoAnterior);
            }
            productoService.ajustarStock(productoId, efectoNuevo);

            movimiento.setProducto(nuevo);
        }

        movimiento.setTipo(tipoNormalizado);
        movimiento.setCantidad(cantidad);
        movimiento.setMotivo(motivo.trim());

        return movimientoRepository.save(movimiento);
    }

    /** Elimina el movimiento y revierte su efecto sobre el stock. */
    @Transactional
    public void eliminarMovimiento(int id) {

        MovimientoInventario movimiento = buscar(id);
        validarEditable(movimiento);

        Producto producto = movimiento.getProducto();

        if (producto != null) {
            if (producto.getStock() == null) {
                throw new NegocioException(HttpStatus.CONFLICT,
                        "El producto no tiene stock registrado");
            }

            int efecto = efecto(movimiento.getTipo(), movimiento.getCantidad());
            int resultante = producto.getStock() - efecto;

            if (resultante < 0) {
                throw new NegocioException(HttpStatus.CONFLICT,
                        "No se puede eliminar: el stock de \"" + producto.getNombre()
                                + "\" quedaría en " + resultante);
            }

            productoService.ajustarStock(producto.getId(), -efecto);
        }

        movimientoRepository.delete(movimiento);
    }

    // ---------------------- auxiliares ----------------------

    private MovimientoInventario buscar(int id) {
        return movimientoRepository.findById(id)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.NOT_FOUND, "El movimiento no existe"));
    }

    /** Los movimientos creados por Compras se gestionan solo desde Compras. */
    private void validarEditable(MovimientoInventario movimiento) {
        String motivo = movimiento.getMotivo();

        if (motivo != null && (motivo.startsWith("Compra #")
                || motivo.startsWith("Anulación de compra #"))) {
            throw new NegocioException(HttpStatus.CONFLICT,
                    "Este movimiento fue generado por una compra. Gestiónalo desde Compras y pagos");
        }
    }

    /** Efecto sobre el stock: ENTRADA suma, SALIDA resta. */
    private int efecto(String tipo, int cantidad) {
        return "ENTRADA".equalsIgnoreCase(tipo) ? cantidad : -cantidad;
    }

    private NegocioException stockNegativo(Producto producto, int resultante) {
        return new NegocioException(HttpStatus.CONFLICT,
                "No se puede aplicar el cambio: el stock de \"" + producto.getNombre()
                        + "\" quedaría en " + resultante);
    }
}