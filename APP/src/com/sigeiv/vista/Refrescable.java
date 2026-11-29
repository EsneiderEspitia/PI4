package com.sigeiv.vista;

/**
 * Contrato para paneles del sistema que pueden refrescar sus datos y catalogos
 * al ser mostrados desde la navegacion lateral de MainFrame.
 */
public interface Refrescable {
    void refrescarDatos();
}
