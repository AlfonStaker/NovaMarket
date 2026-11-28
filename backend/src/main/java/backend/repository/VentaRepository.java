
package backend.repository;

import backend.model.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface VentaRepository
        extends JpaRepository<Venta, Integer> {

    @Query("""
        SELECT COUNT(v)
        FROM Venta v
        WHERE v.fecha = :fecha
        """)
    long contarVentasDelDia(
            @Param("fecha") LocalDate fecha
    );

    @Query("""
        SELECT COUNT(v)
        FROM Venta v
        WHERE v.fecha >= :inicio
          AND v.fecha < :fin
        """)
    long contarVentasEntreFechas(
            @Param("inicio") LocalDate inicio,
            @Param("fin") LocalDate fin
    );

    @Query("""
        SELECT COALESCE(SUM(v.total), 0)
        FROM Venta v
        WHERE v.fecha >= :inicio
          AND v.fecha < :fin
        """)
    Double sumarImporteVentasEntreFechas(
            @Param("inicio") LocalDate inicio,
            @Param("fin") LocalDate fin
    );
}
