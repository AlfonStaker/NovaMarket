
package backend.repository;

import backend.model.MovimientoInventario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

import java.util.List;

public interface MovimientoInventarioRepository
        extends JpaRepository<MovimientoInventario, Integer> {

    @Query("""
        SELECT m
        FROM MovimientoInventario m
        JOIN FETCH m.producto
        LEFT JOIN FETCH m.usuario
        ORDER BY m.fecha DESC, m.id DESC
        """)
    List<MovimientoInventario> listarConProductoYUsuario();

    Optional<MovimientoInventario> findByVenta_Id(Integer ventaId);
}
