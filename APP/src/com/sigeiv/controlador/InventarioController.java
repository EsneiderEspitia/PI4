package com.sigeiv.controlador;

import com.sigeiv.dao.ProductoDAO;
import com.sigeiv.modelo.Producto;
import java.util.ArrayList;
import java.util.List;

/**
 * Controlador de logica de negocio para el Control y Auditoria de Inventario.
 * Calcula valorizaciones, estados criticos y metricas de stock con optimizacion en memoria.
 */
public class InventarioController {

    private final ProductoDAO productoDAO;

    public static class MetricasInventario {
        public int totalProductos;
        public int totalOptimo;
        public int totalPreventivo;
        public int totalCritico;
        public double valorTotal;
    }

    public InventarioController() {
        this.productoDAO = new ProductoDAO();
    }

    public InventarioController(ProductoDAO productoDAO) {
        this.productoDAO = productoDAO;
    }

    public List<Producto> listarInventario(boolean soloStockBajo) {
        if (soloStockBajo) {
            return productoDAO.productosStockBajo();
        }
        return productoDAO.listarTodos();
    }

    public int obtenerTotalProductos() {
        return productoDAO.listarTodos().size();
    }

    public int obtenerTotalStockBajo() {
        return productoDAO.productosStockBajo().size();
    }

    /**
     * Calcula métricas completas de inventario en una única pasada en memoria (0 consultas adicionales).
     */
    public MetricasInventario calcularMetricas(List<Producto> productos) {
        MetricasInventario m = new MetricasInventario();
        if (productos == null) return m;
        m.totalProductos = productos.size();
        for (Producto p : productos) {
            m.valorTotal += (p.getPrecio() * p.getStockActual());
            String sem = determinarEstadoSemaforo(p);
            if ("OPTIMO".equals(sem)) m.totalOptimo++;
            else if ("PREVENTIVO".equals(sem)) m.totalPreventivo++;
            else if ("CRITICO".equals(sem)) m.totalCritico++;
        }
        return m;
    }

    /**
     * Filtra una lista de productos en memoria según el semáforo sin consultar la BD.
     */
    public List<Producto> filtrarListaPorSemaforo(List<Producto> origen, String estadoFiltro) {
        if (origen == null) return new ArrayList<>();
        if (estadoFiltro == null || "TODOS".equalsIgnoreCase(estadoFiltro)) {
            return new ArrayList<>(origen);
        }
        List<Producto> filtrados = new ArrayList<>();
        for (Producto p : origen) {
            if (estadoFiltro.equalsIgnoreCase(determinarEstadoSemaforo(p))) {
                filtrados.add(p);
            }
        }
        return filtrados;
    }

    /**
     * Calcula la valorizacion total del inventario fisico en moneda local:
     * Sumatoria de (precio_unitario * stock_actual).
     */
    public double calcularValorTotalInventario() {
        double total = 0.0;
        List<Producto> productos = productoDAO.listarTodos();
        for (Producto p : productos) {
            total += (p.getPrecio() * p.getStockActual());
        }
        return total;
    }

    /**
     * Determina el estado de semaforización tricolor oficial (Fase 5 - RF-11):
     * - VERDE (ÓPTIMO): Stock > Stock Mínimo * 1.5
     * - AMARILLO (PREVENTIVO): Stock Mínimo < Stock <= Stock Mínimo * 1.5
     * - ROJO (CRÍTICO / AGOTADO): Stock <= Stock Mínimo o Stock = 0
     */
    public String determinarEstadoSemaforo(Producto p) {
        if (p == null) return "DESCONOCIDO";
        int stock = p.getStockActual();
        int min = p.getStockMinimo();
        if (stock <= min || stock <= 0) {
            return "CRITICO";
        } else if (stock <= min * 1.5) {
            return "PREVENTIVO";
        } else {
            return "OPTIMO";
        }
    }

    /**
     * Cuenta el total de productos en estado Óptimo (Verde).
     */
    public int obtenerTotalOptimo() {
        int count = 0;
        for (Producto p : productoDAO.listarTodos()) {
            if ("OPTIMO".equals(determinarEstadoSemaforo(p))) count++;
        }
        return count;
    }

    /**
     * Cuenta el total de productos en estado Preventivo (Amarillo).
     */
    public int obtenerTotalPreventivo() {
        int count = 0;
        for (Producto p : productoDAO.listarTodos()) {
            if ("PREVENTIVO".equals(determinarEstadoSemaforo(p))) count++;
        }
        return count;
    }

    /**
     * Cuenta el total de productos en estado Crítico / Agotado (Rojo).
     */
    public int obtenerTotalCritico() {
        int count = 0;
        for (Producto p : productoDAO.listarTodos()) {
            if ("CRITICO".equals(determinarEstadoSemaforo(p))) count++;
        }
        return count;
    }

    /**
     * Filtra el inventario por estado del semáforo: "TODOS", "OPTIMO", "PREVENTIVO", "CRITICO".
     */
    public List<Producto> filtrarPorSemaforo(String estadoFiltro) {
        if (estadoFiltro == null || "TODOS".equalsIgnoreCase(estadoFiltro)) {
            return productoDAO.listarTodos();
        }
        List<Producto> filtrados = new ArrayList<>();
        for (Producto p : productoDAO.listarTodos()) {
            if (estadoFiltro.equalsIgnoreCase(determinarEstadoSemaforo(p))) {
                filtrados.add(p);
            }
        }
        return filtrados;
    }
}
