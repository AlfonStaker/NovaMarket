
package backend.service;

import backend.model.Producto;
import backend.repository.ProductoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<Producto> listarProductos() {
        return productoRepository.findAll(
                Sort.by(Sort.Direction.ASC, "id")
        );
    }

    @Transactional(readOnly = true)
    public Producto buscarPorId(int id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new NegocioException(
                        HttpStatus.NOT_FOUND,
                        "El producto no existe"
                ));
    }

    @Transactional
    public Producto agregarProducto(Producto producto) {
        validarProducto(producto);
        producto.setId(null);

        if (producto.getStock() == null) {
            producto.setStock(0);
        }

        return productoRepository.save(producto);
    }

    @Transactional
    public Producto actualizarProducto(
            int id,
            Producto datos) {

        validarProducto(datos);

        Producto actual = buscarPorId(id);

        actual.setNombre(datos.getNombre().trim());
        actual.setPrecio(datos.getPrecio());

        // El stock se gestiona desde inventario, compras y ventas.
        // No se sobrescribe aquí para evitar perder movimientos.


        // Temporalmente se permite editar el stock para el Avance 2.
        ////////////////////////////////////
        if (datos.getStock() != null) {
            if (datos.getStock() < 0) {
                throw new NegocioException(
                        HttpStatus.BAD_REQUEST,
                        "El stock no puede ser negativo"
                );
            }

            actual.setStock(datos.getStock());
        }
        ///////////////////////////////////////////////////////////////////// 
        
        
        if (datos.getCategoria() != null) {
            actual.setCategoria(datos.getCategoria());
        }

        if (datos.getProveedor() != null) {
            actual.setProveedor(datos.getProveedor());
        }

        return productoRepository.save(actual);
    }

    @Transactional
    public boolean eliminarProducto(int id) {
        if (!productoRepository.existsById(id)) {
            return false;
        }

        productoRepository.deleteById(id);
        return true;
    }

    @Transactional
    public Producto ajustarStock(int id, int cantidad) {
        Producto producto = buscarPorId(id);

        if (producto.getStock() == null) {
            throw new NegocioException(
                    HttpStatus.CONFLICT,
                    "El producto no tiene stock registrado"
            );
        }

        long resultado = (long) producto.getStock() + cantidad;

        if (resultado < 0) {
            throw new NegocioException(
                    HttpStatus.CONFLICT,
                    "Stock insuficiente para el producto: "
                            + producto.getNombre()
            );
        }

        if (resultado > Integer.MAX_VALUE) {
            throw new NegocioException(
                    HttpStatus.BAD_REQUEST,
                    "La cantidad de stock supera el límite permitido"
            );
        }

        producto.setStock((int) resultado);

        return productoRepository.save(producto);
    }

    @Transactional(readOnly = true)
    public List<Producto> buscarProductosConStockBajo(Integer limite) {
        if (limite == null || limite < 0) {
            throw new NegocioException(
                    HttpStatus.BAD_REQUEST,
                    "El límite de stock debe ser cero o mayor"
            );
        }

        return productoRepository.buscarProductosConStockBajo(limite);
    }

    private void validarProducto(Producto producto) {
        if (producto == null) {
            throw new NegocioException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos del producto son obligatorios"
            );
        }

        if (producto.getNombre() == null
                || producto.getNombre().isBlank()) {
            throw new NegocioException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del producto es obligatorio"
            );
        }

        if (producto.getPrecio() == null
                || !Double.isFinite(producto.getPrecio())
                || producto.getPrecio() < 0) {
            throw new NegocioException(
                    HttpStatus.BAD_REQUEST,
                    "El precio debe ser un número válido mayor o igual a cero"
            );
        }
    }
}
