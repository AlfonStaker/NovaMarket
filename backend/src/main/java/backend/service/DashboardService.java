
package backend.service;

import backend.model.Dashboard;
import backend.repository.ProductoRepository;
import backend.repository.VentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;

@Service
public class DashboardService {

    private static final int LIMITE_STOCK_BAJO = 10;

    private final ProductoRepository productoRepository;
    private final VentaRepository ventaRepository;

    public DashboardService(
            ProductoRepository productoRepository,
            VentaRepository ventaRepository) {
        this.productoRepository = productoRepository;
        this.ventaRepository = ventaRepository;
    }

    @Transactional(readOnly = true)
    public Dashboard obtenerDatosDashboard() {

        LocalDate hoy = LocalDate.now();
        YearMonth mesActual = YearMonth.from(hoy);

        LocalDate inicioMes = mesActual.atDay(1);
        LocalDate inicioMesSiguiente =
                mesActual.plusMonths(1).atDay(1);

        int totalProductos = Math.toIntExact(
                productoRepository.count()
        );

        int stockBajo = Math.toIntExact(
                productoRepository.contarProductosConStockBajo(
                        LIMITE_STOCK_BAJO
                )
        );

        int ventasHoy = Math.toIntExact(
                ventaRepository.contarVentasDelDia(hoy)
        );

        int ventasMes = Math.toIntExact(
                ventaRepository.contarVentasEntreFechas(
                        inicioMes,
                        inicioMesSiguiente
                )
        );

        return new Dashboard(
                totalProductos,
                stockBajo,
                ventasHoy,
                ventasMes
        );
    }
}
