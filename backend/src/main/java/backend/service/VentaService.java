
package backend.service;

import backend.model.Producto;
import backend.model.Venta;
import backend.repository.ProductoRepository;
import backend.repository.VentaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import backend.model.MovimientoInventario;
import backend.repository.MovimientoInventarioRepository;

@Service
public class VentaService {

    private final VentaRepository ventaRepository;
    private final ProductoRepository productoRepository;

    private final MovimientoInventarioRepository movimientoRepository;

    public VentaService(
        VentaRepository ventaRepository,
        ProductoRepository productoRepository,
        MovimientoInventarioRepository movimientoRepository) {

        this.ventaRepository = ventaRepository;
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        }

    @Transactional(readOnly = true)
    public List<Venta> listarVentas() {
        return ventaRepository.findAll();
    }

    @Transactional
    public Venta registrarVenta(
            int productoId,
            int cantidad,
            String cliente) {

        validarVenta(cantidad, cliente);

        Producto producto = obtenerProducto(productoId);

        if (producto.getStock() == null
                || producto.getStock() < cantidad) {
            throw new NegocioException(
                    HttpStatus.CONFLICT,
                    "Stock insuficiente para el producto "
                            + producto.getNombre()
            );
        }

        if (producto.getPrecio() == null
                || producto.getPrecio() < 0
                || !Double.isFinite(producto.getPrecio())) {
            throw new NegocioException(
                    HttpStatus.CONFLICT,
                    "El producto tiene un precio inválido"
            );
        }

        double precioUnitario = redondear(producto.getPrecio());
        double total = calcularTotal(precioUnitario, cantidad);

        // Se guarda el stock actualizado dentro de esta transacción.
        producto.setStock(producto.getStock() - cantidad);
        productoRepository.save(producto);

        Venta venta = new Venta(
                null,
                producto,
                cantidad,
                precioUnitario,
                total,
                cliente.trim(),
                LocalDate.now(),
                null
        );

        Venta ventaGuardada = ventaRepository.save(venta);

        // Registrar la salida de inventario asociada a la venta.
        MovimientoInventario movimiento = new MovimientoInventario(
                null,
                producto,
                "SALIDA",
                cantidad,
                "Venta #" + ventaGuardada.getId(),
                LocalDate.now(),
                null
);

movimiento.setVenta(ventaGuardada);
movimientoRepository.save(movimiento);

return ventaGuardada;
    }

    @Transactional
    public Venta actualizarVenta(
            int id,
            int productoId,
            int cantidad,
            String cliente) {

        validarVenta(cantidad, cliente);

        Venta venta = ventaRepository.findById(id)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.NOT_FOUND,
                        "La venta no existe"
                ));

        Producto anterior = venta.getProducto();
        Producto nuevo = obtenerProducto(productoId);

        if (nuevo.getStock() == null) {
            throw new NegocioException(
                    HttpStatus.CONFLICT,
                    "El producto no tiene stock registrado"
            );
        }

        if (nuevo.getPrecio() == null
                || nuevo.getPrecio() < 0
                || !Double.isFinite(nuevo.getPrecio())) {
            throw new NegocioException(
                    HttpStatus.CONFLICT,
                    "El producto tiene un precio inválido"
            );
        }

        boolean mismoProducto = anterior != null
                && anterior.getId().equals(nuevo.getId());

        if (mismoProducto) {
            int cantidadAnterior = venta.getCantidad();
            int diferencia = cantidad - cantidadAnterior;

            // Una diferencia positiva consume stock adicional.
            if (diferencia > 0 && nuevo.getStock() < diferencia) {
                throw new NegocioException(
                        HttpStatus.CONFLICT,
                        "Stock insuficiente para ampliar la venta"
                );
            }

            nuevo.setStock(nuevo.getStock() - diferencia);
            productoRepository.save(nuevo);

        } else {
            if (nuevo.getStock() < cantidad) {
                throw new NegocioException(
                        HttpStatus.CONFLICT,
                        "Stock insuficiente para el nuevo producto"
                );
            }

            if (anterior != null) {
                anterior.setStock(
                        anterior.getStock() + venta.getCantidad()
                );
                productoRepository.save(anterior);
            }

            nuevo.setStock(nuevo.getStock() - cantidad);
            productoRepository.save(nuevo);

            venta.setProducto(nuevo);
        }

        double precio = redondear(nuevo.getPrecio());

        venta.setCantidad(cantidad);
        venta.setPrecioUnitario(precio);
        venta.setTotal(calcularTotal(precio, cantidad));
        venta.setCliente(cliente.trim());

        
        Venta ventaGuardada = ventaRepository.save(venta);

        // Buscar el movimiento asociado a esta venta.
        MovimientoInventario movimiento = movimientoRepository
                .findByVenta_Id(ventaGuardada.getId())
                .orElseGet(MovimientoInventario::new);

        // Actualizar los datos del movimiento sin volver a descontar stock.
        movimiento.setProducto(nuevo);
        movimiento.setTipo("SALIDA");
        movimiento.setCantidad(cantidad);
        movimiento.setMotivo("Venta #" + ventaGuardada.getId());
        movimiento.setFecha(ventaGuardada.getFecha());
        movimiento.setVenta(ventaGuardada);

        movimientoRepository.save(movimiento);

        return ventaGuardada;

    }
    
        @Transactional
        public void eliminarVenta(int id) {
        Venta venta = ventaRepository.findById(id)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.NOT_FOUND,
                        "La venta no existe"
                ));

        Producto producto = venta.getProducto();
        int cantidad = venta.getCantidad();

        if (producto == null || producto.getStock() == null) {
                throw new NegocioException(
                        HttpStatus.CONFLICT,
                        "No se puede devolver el stock porque el producto no tiene stock registrado"
                );
        }

        // Buscar el movimiento original de la venta.
        MovimientoInventario movimientoOriginal = movimientoRepository
                .findByVenta_Id(venta.getId())
                .orElse(null);

        // Devolver al stock las unidades vendidas.
        producto.setStock(producto.getStock() + cantidad);
        productoRepository.save(producto);

        if (movimientoOriginal != null) {
                // Desvincular antes de eliminar la venta para respetar la FK.
                movimientoOriginal.setVenta(null);
                movimientoOriginal.setMotivo("Venta eliminada #" + id);
                movimientoRepository.saveAndFlush(movimientoOriginal);
        }

        // Registrar la devolución como una entrada compensatoria.
        MovimientoInventario anulacion = new MovimientoInventario(
                null,
                producto,
                "ENTRADA",
                cantidad,
                "Anulación de venta #" + id,
                LocalDate.now(),
                null
        );

        movimientoRepository.save(anulacion);

        // El movimiento ya no referencia la venta.
        ventaRepository.delete(venta);
        }


    private Producto obtenerProducto(int id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.NOT_FOUND,
                        "El producto no existe"
                ));
    }

    private void validarVenta(int cantidad, String cliente) {
        if (cantidad <= 0) {
            throw new NegocioException(
                    HttpStatus.BAD_REQUEST,
                    "La cantidad debe ser mayor a cero"
            );
        }

        if (cliente == null || cliente.isBlank()) {
            throw new NegocioException(
                    HttpStatus.BAD_REQUEST,
                    "Debes indicar el nombre del cliente"
            );
        }

        if (cliente.trim().length() > 150) {
            throw new NegocioException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del cliente no puede superar 150 caracteres"
            );
        }
    }

    private double calcularTotal(double precio, int cantidad) {
        return BigDecimal.valueOf(precio)
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private double redondear(double valor) {
        return BigDecimal.valueOf(valor)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
