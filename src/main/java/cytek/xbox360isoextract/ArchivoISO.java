package cytek.xbox360isoextract;

import javafx.beans.property.*;

enum EstadoExtraccion {
    PENDIENTE,
    COMPLETADO,
    FALLIDO
}

public class ArchivoISO {
    private final SimpleStringProperty nombre;
    private final SimpleStringProperty ubicacion;
    private final SimpleStringProperty tamano;
    private final SimpleBooleanProperty seleccionado;
    private final ObjectProperty<EstadoExtraccion> estado;

    public ArchivoISO(String nombre, String ubicacion, String tamano) {
        this.nombre = new SimpleStringProperty(nombre);
        this.ubicacion = new SimpleStringProperty(ubicacion);
        this.tamano = new SimpleStringProperty(tamano);
        this.seleccionado = new SimpleBooleanProperty(false);
        this.estado = new SimpleObjectProperty<>(EstadoExtraccion.PENDIENTE);
    }

    public String getNombre() { return nombre.get(); }
    public String getUbicacion() { return ubicacion.get(); }
    public String getTamano() { return tamano.get(); }

    public boolean isSeleccionado() {
        return seleccionado.get();
    }

    public void setSeleccionado(boolean seleccionado) {
        this.seleccionado.set(seleccionado);
    }

    public BooleanProperty seleccionadoProperty() {
        return seleccionado;
    }

    public EstadoExtraccion getEstado() {
        return estado.get();
    }

    public void setEstado(EstadoExtraccion estado) {
        this.estado.set(estado);
    }

    public ObjectProperty<EstadoExtraccion> estadoProperty() {
        return estado;
    }
}