package mx.edu.uth.GPS_360.dto;

import java.io.Serializable;

public class EliminarResponse implements Serializable {

    private boolean eliminado;
    private String mensaje;

    public EliminarResponse() {
    }

    public EliminarResponse(boolean eliminado, String mensaje) {
        this.eliminado = eliminado;
        this.mensaje = mensaje;
    }

    public boolean isEliminado() {
        return eliminado;
    }

    public void setEliminado(boolean eliminado) {
        this.eliminado = eliminado;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }
}
