
package backend.repository;

import backend.model.Compra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CompraRepository
        extends JpaRepository<Compra, Integer> {

    @Query("""
        SELECT c
        FROM Compra c
        JOIN FETCH c.proveedor
        JOIN FETCH c.producto
        ORDER BY c.id DESC
        """)
    List<Compra> listarComprasConRelaciones();
}
