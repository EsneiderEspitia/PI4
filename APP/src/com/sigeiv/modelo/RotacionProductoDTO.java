package com.sigeiv.modelo;

/**
 * Data Transfer Object para el Reporte de Rotacion y Analisis de Movimiento de Asadores (Fase 6 - RF-12).
 * Clasifica referencias de mayor rotacion vs. modelos inmovilizados segun el ratio de salida.
 */
public class RotacionProductoDTO {

    private int idProducto;
    private String codigoSku;
    private String nombreProducto;
    private String nombreCategoria;
    private int stockActual;
    private int stockMinimo;
    private int totalSalidas;
    private int totalEntradas;
    private String ultimoMovimiento;

    public RotacionProductoDTO() {}

    public RotacionProductoDTO(int idProducto, String codigoSku, String nombreProducto,
                               String nombreCategoria, int stockActual, int stockMinimo,
                               int totalSalidas, int totalEntradas, String ultimoMovimiento) {
        this.idProducto = idProducto;
        this.codigoSku = codigoSku;
        this.nombreProducto = nombreProducto;
        this.nombreCategoria = nombreCategoria;
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
        this.totalSalidas = totalSalidas;
        this.totalEntradas = totalEntradas;
        this.ultimoMovimiento = ultimoMovimiento != null ? ultimoMovimiento : "Sin registros";
    }

    public int getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(int idProducto) {
        this.idProducto = idProducto;
    }

    public String getCodigoSku() {
        return codigoSku;
    }

    public void setCodigoSku(String codigoSku) {
        this.codigoSku = codigoSku;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public void setNombreProducto(String nombreProducto) {
        this.nombreProducto = nombreProducto;
    }

    public String getNombreCategoria() {
        return nombreCategoria;
    }

    public void setNombreCategoria(String nombreCategoria) {
        this.nombreCategoria = nombreCategoria;
    }

    public int getStockActual() {
        return stockActual;
    }

    public void setStockActual(int stockActual) {
        this.stockActual = stockActual;
    }

    public int getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(int stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    public int getTotalSalidas() {
        return totalSalidas;
    }

    public void setTotalSalidas(int totalSalidas) {
        this.totalSalidas = totalSalidas;
    }

    public int getTotalEntradas() {
        return totalEntradas;
    }

    public void setTotalEntradas(int totalEntradas) {
        this.totalEntradas = totalEntradas;
    }

    public String getUltimoMovimiento() {
        return ultimoMovimiento;
    }

    public void setUltimoMovimiento(String ultimoMovimiento) {
        this.ultimoMovimiento = ultimoMovimiento;
    }

    /**
     * Calcula la clasificacion tecnica de rotacion:
     * - ALTA ROTACION: Salidas >= 5
     * - ROTACION MEDIA: 1 <= Salidas < 5
     * - INMOVILIZADO / BAJA: Salidas == 0
     */
    public String getClasificacionRotacion() {
        if (totalSalidas >= 5) {
            return "ALTA ROTACION";
        } else if (totalSalidas > 0) {
            return "ROTACION MEDIA";
        } else {
            return "INMOVILIZADO";
        }
    }
}
