package com.sigeiv.controlador;

import com.sigeiv.dao.KardexDAO;
import com.sigeiv.dao.ProductoDAO;
import com.sigeiv.modelo.Kardex;
import com.sigeiv.modelo.Producto;

import java.util.ArrayList;
import java.util.List;

/**
 * Controlador de lógica de negocio para el Visor de Kardex y Trazabilidad (Fase 5 - RF-10, RF-11).
 * Calcula métricas consolidadas en memoria evitando consultas redundantes a la base de datos.
 */
public class KardexController {

    private final KardexDAO kardexDAO;
    private final ProductoDAO productoDAO;

    public static class MetricasKardex {
        public int totalEntradas;
        public int totalSalidas;
        public int saldoActual;
        public double valorizacionSaldo;
        public double indiceRotacion;
    }

    public KardexController() {
        this.kardexDAO = new KardexDAO();
        this.productoDAO = new ProductoDAO();
    }

    public KardexController(KardexDAO kardexDAO, ProductoDAO productoDAO) {
        this.kardexDAO = kardexDAO;
        this.productoDAO = productoDAO;
    }

    public List<Kardex> listarKardexPorProducto(int idProducto) {
        if (idProducto <= 0) {
            return new ArrayList<>();
        }
        return kardexDAO.listarKardexPorProducto(idProducto);
    }

    public List<Kardex> listarTodoKardex() {
        return kardexDAO.listarTodoKardex();
    }

    public List<Kardex> buscarPorSkuONombre(String filtro) {
        if (filtro == null || filtro.trim().isEmpty()) {
            return kardexDAO.listarTodoKardex();
        }
        return kardexDAO.buscarPorSkuONombre(filtro.trim());
    }

    /**
     * Calcula todas las metricas del Kardex de un producto a partir de su lista ya cargada.
     */
    public MetricasKardex calcularMetricasProducto(int idProducto, List<Kardex> movimientos, Producto productoCatalogo) {
        MetricasKardex m = new MetricasKardex();
        if (movimientos != null && !movimientos.isEmpty()) {
            for (Kardex k : movimientos) {
                m.totalEntradas += k.getCantidadEntrada();
                m.totalSalidas += k.getCantidadSalida();
            }
            Kardex ultimo = movimientos.get(movimientos.size() - 1);
            m.saldoActual = ultimo.getSaldoStock();
            m.valorizacionSaldo = ultimo.getCostoTotalSaldo();
        } else {
            Producto p = productoCatalogo != null ? productoCatalogo : productoDAO.buscarPorId(idProducto);
            if (p != null) {
                m.saldoActual = p.getStockActual();
                double costo = p.getCostoEstandar() > 0 ? p.getCostoEstandar() : p.getPrecio();
                m.valorizacionSaldo = p.getStockActual() * costo;
            }
        }
        if (m.saldoActual == 0 && m.totalSalidas == 0) {
            m.indiceRotacion = 0.0;
        } else {
            m.indiceRotacion = (double) m.totalSalidas / Math.max(m.saldoActual, 1);
        }
        return m;
    }

    public int obtenerTotalEntradas(int idProducto) {
        if (idProducto <= 0) return 0;
        return kardexDAO.obtenerTotalEntradas(idProducto);
    }

    public int obtenerTotalSalidas(int idProducto) {
        if (idProducto <= 0) return 0;
        return kardexDAO.obtenerTotalSalidas(idProducto);
    }

    public int obtenerSaldoActual(int idProducto) {
        List<Kardex> movimientos = kardexDAO.listarKardexPorProducto(idProducto);
        if (!movimientos.isEmpty()) {
            return movimientos.get(movimientos.size() - 1).getSaldoStock();
        }
        Producto p = productoDAO.buscarPorId(idProducto);
        return p != null ? p.getStockActual() : 0;
    }

    public double calcularValorizacionSaldo(int idProducto) {
        List<Kardex> movimientos = kardexDAO.listarKardexPorProducto(idProducto);
        if (!movimientos.isEmpty()) {
            return movimientos.get(movimientos.size() - 1).getCostoTotalSaldo();
        }
        Producto p = productoDAO.buscarPorId(idProducto);
        if (p == null) return 0.0;
        double costo = p.getCostoEstandar() > 0 ? p.getCostoEstandar() : p.getPrecio();
        return p.getStockActual() * costo;
    }

    public List<Producto> listarProductosDisponibles() {
        return productoDAO.listarTodos();
    }

    public int contarAsientosTotales() {
        return kardexDAO.contarAsientosTotales();
    }

    public double calcularIndiceRotacion(int idProducto) {
        int salidas = obtenerTotalSalidas(idProducto);
        int saldo = obtenerSaldoActual(idProducto);
        if (saldo == 0 && salidas == 0) return 0.0;
        return (double) salidas / (Math.max(saldo, 1));
    }
}
