package com.sigeiv.modelo;

/**
 * Data Transfer Object para el Reporte de Valorizacion Economica del Inventario (Fase 6 - RF-12).
 * Consolida cantidades fisicas, valoracion por costo estandar de taller y precio comercial de venta.
 */
public class ValorizacionInventarioDTO {

    private int idCategoria;
    private String nombreCategoria;
    private int totalReferencias;
    private int totalUnidadesStock;
    private double valorCostoFabricacion;
    private double valorPrecioComercial;
    private double margenBrutoPotencial;

    public ValorizacionInventarioDTO() {}

    public ValorizacionInventarioDTO(int idCategoria, String nombreCategoria, int totalReferencias,
                                   int totalUnidadesStock, double valorCostoFabricacion,
                                   double valorPrecioComercial, double margenBrutoPotencial) {
        this.idCategoria = idCategoria;
        this.nombreCategoria = nombreCategoria;
        this.totalReferencias = totalReferencias;
        this.totalUnidadesStock = totalUnidadesStock;
        this.valorCostoFabricacion = valorCostoFabricacion;
        this.valorPrecioComercial = valorPrecioComercial;
        this.margenBrutoPotencial = margenBrutoPotencial;
    }

    public int getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(int idCategoria) {
        this.idCategoria = idCategoria;
    }

    public String getNombreCategoria() {
        return nombreCategoria;
    }

    public void setNombreCategoria(String nombreCategoria) {
        this.nombreCategoria = nombreCategoria;
    }

    public int getTotalReferencias() {
        return totalReferencias;
    }

    public void setTotalReferencias(int totalReferencias) {
        this.totalReferencias = totalReferencias;
    }

    public int getTotalUnidadesStock() {
        return totalUnidadesStock;
    }

    public void setTotalUnidadesStock(int totalUnidadesStock) {
        this.totalUnidadesStock = totalUnidadesStock;
    }

    public double getValorCostoFabricacion() {
        return valorCostoFabricacion;
    }

    public void setValorCostoFabricacion(double valorCostoFabricacion) {
        this.valorCostoFabricacion = valorCostoFabricacion;
    }

    public double getValorPrecioComercial() {
        return valorPrecioComercial;
    }

    public void setValorPrecioComercial(double valorPrecioComercial) {
        this.valorPrecioComercial = valorPrecioComercial;
    }

    public double getMargenBrutoPotencial() {
        return margenBrutoPotencial;
    }

    public void setMargenBrutoPotencial(double margenBrutoPotencial) {
        this.margenBrutoPotencial = margenBrutoPotencial;
    }

    public double getPorcentajeMargen() {
        if (valorPrecioComercial <= 0) return 0.0;
        return (margenBrutoPotencial / valorPrecioComercial) * 100.0;
    }
}
