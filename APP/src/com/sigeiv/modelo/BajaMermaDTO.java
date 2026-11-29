package com.sigeiv.modelo;

/**
 * Data Transfer Object para el Historial de Bajas y Mermas Tecnicas (Fase 6 - RF-09, RF-12).
 * Contiene el registro de asadores dados de baja, causales tecnicas y trazabilidad de autorizaciones gerenciales.
 */
public class BajaMermaDTO {

    private int idMovimiento;
    private String numeroDocumento;
    private String fechaHora;
    private String codigoSku;
    private String nombreProducto;
    private int cantidadBaja;
    private double costoUnitario;
    private double perdidaTotal;
    private String observacionesCausal;
    private String solicitadoPor;
    private String autorizadoPor;
    private String estadoAutorizacion;

    public BajaMermaDTO() {}

    public BajaMermaDTO(int idMovimiento, String numeroDocumento, String fechaHora,
                       String codigoSku, String nombreProducto, int cantidadBaja,
                       double costoUnitario, double perdidaTotal, String observacionesCausal,
                       String solicitadoPor, String autorizadoPor, String estadoAutorizacion) {
        this.idMovimiento = idMovimiento;
        this.numeroDocumento = numeroDocumento;
        this.fechaHora = fechaHora;
        this.codigoSku = codigoSku;
        this.nombreProducto = nombreProducto;
        this.cantidadBaja = cantidadBaja;
        this.costoUnitario = costoUnitario;
        this.perdidaTotal = perdidaTotal;
        this.observacionesCausal = observacionesCausal;
        this.solicitadoPor = solicitadoPor;
        this.autorizadoPor = autorizadoPor;
        this.estadoAutorizacion = estadoAutorizacion;
    }

    public int getIdMovimiento() {
        return idMovimiento;
    }

    public void setIdMovimiento(int idMovimiento) {
        this.idMovimiento = idMovimiento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public String getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(String fechaHora) {
        this.fechaHora = fechaHora;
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

    public int getCantidadBaja() {
        return cantidadBaja;
    }

    public void setCantidadBaja(int cantidadBaja) {
        this.cantidadBaja = cantidadBaja;
    }

    public double getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(double costoUnitario) {
        this.costoUnitario = costoUnitario;
    }

    public double getPerdidaTotal() {
        return perdidaTotal;
    }

    public void setPerdidaTotal(double perdidaTotal) {
        this.perdidaTotal = perdidaTotal;
    }

    public String getObservacionesCausal() {
        return observacionesCausal;
    }

    public void setObservacionesCausal(String observacionesCausal) {
        this.observacionesCausal = observacionesCausal;
    }

    public String getSolicitadoPor() {
        return solicitadoPor;
    }

    public void setSolicitadoPor(String solicitadoPor) {
        this.solicitadoPor = solicitadoPor;
    }

    public String getAutorizadoPor() {
        return autorizadoPor;
    }

    public void setAutorizadoPor(String autorizadoPor) {
        this.autorizadoPor = autorizadoPor;
    }

    public String getEstadoAutorizacion() {
        return estadoAutorizacion;
    }

    public void setEstadoAutorizacion(String estadoAutorizacion) {
        this.estadoAutorizacion = estadoAutorizacion;
    }
}
