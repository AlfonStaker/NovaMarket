package backend.repository;

import backend.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductoRepository
        extends JpaRepository<Producto, Integer> {

    @Query("""
        SELECT p
        FROM Producto p
        WHERE p.stock IS NOT NULL
          AND p.stock < :limite
        ORDER BY p.stock ASC, p.nombre ASC
        """)
    List<Producto> buscarProductosConStockBajo(
            @Param("limite") Integer limite
    );

    @Query("""
        SELECT COUNT(p)
        FROM Producto p
        WHERE p.stock IS NOT NULL
          AND p.stock < :limite
        """)
    long contarProductosConStockBajo(
            @Param("limite") Integer limite
    );
}
