package backend.model;

public class Dashboard {

    private int productos;
    private int stockBajo;
    private int ventasHoy;
    private int ventasMes;

    public Dashboard() {
    }

    public Dashboard(int productos, int stockBajo, int ventasHoy, int ventasMes) {
        this.productos = productos;
        this.stockBajo = stockBajo;
        this.ventasHoy = ventasHoy;
        this.ventasMes = ventasMes;
    }

    public int getProductos() {
        return productos;
    }

    public void setProductos(int productos) {
        this.productos = productos;
    }

    public int getStockBajo() {
        return stockBajo;
    }

    public void setStockBajo(int stockBajo) {
        this.stockBajo = stockBajo;
    }

    public int getVentasHoy() {
        return ventasHoy;
    }

    public void setVentasHoy(int ventasHoy) {
        this.ventasHoy = ventasHoy;
    }

    public int getVentasMes() {
        return ventasMes;
    }

    public void setVentasMes(int ventasMes) {
        this.ventasMes = ventasMes;
    }
}
