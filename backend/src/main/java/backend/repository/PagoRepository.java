
package backend.repository;

import backend.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PagoRepository
        extends JpaRepository<Pago, Integer> {

    boolean existsByCompraId(Integer compraId);

    boolean existsByCompraIdAndFechaBefore(
            Integer compraId,
            LocalDate fecha
    );

    @Query("""
        SELECT COALESCE(SUM(p.monto), 0)
        FROM Pago p
        WHERE p.compra.id = :compraId
        """)
    BigDecimal totalPagadoPorCompra(
            @Param("compraId") Integer compraId
    );

    @Query("""
        SELECT p.compra.id, COALESCE(SUM(p.monto), 0)
        FROM Pago p
        GROUP BY p.compra.id
        """)
    List<Object[]> totalesPagados();
}
