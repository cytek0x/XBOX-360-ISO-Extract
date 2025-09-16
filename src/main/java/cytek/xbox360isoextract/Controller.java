package cytek.xbox360isoextract;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import java.io.*;
import java.net.URL;
import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

public class Controller implements Initializable {

    private Stage stage;
    private ResourceBundle resources;

    public void setStage(Stage stage) { this.stage = stage; }

    @FXML
    private void setLanguageSpanish() { loadLanguage("es"); }

    @FXML
    private void setLanguageEnglish() { loadLanguage("en"); }

    @FXML
    private void mostrarVentanaAcercaDe() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle(resources.getString("about.title"));
        alert.setHeaderText(resources.getString("about.header"));
        alert.setContentText(resources.getString("about.content"));

        alert.getDialogPane().getStylesheets().add(Objects.requireNonNull(getClass().getResource("style.css")).toExternalForm());
        ButtonType okButton = new ButtonType(resources.getString("about.ok"), ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(okButton);
        Stage alertStage = (Stage) alert.getDialogPane().getScene().getWindow();
        alertStage.getIcons().add(new Image(
                Objects.requireNonNull(getClass().getResourceAsStream("icon.png"))
        ));
        ImageView customIcon = new ImageView(
                new Image(Objects.requireNonNull(getClass().getResourceAsStream("icon.png")))
        );
        customIcon.setFitHeight(80);
        customIcon.setFitWidth(80);
        alert.setGraphic(customIcon);
        alert.showAndWait();
    }

    @FXML private Button btnOrigen;
    @FXML private TextField txtRutaOrigen;
    @FXML private Button btnDestino;
    @FXML private TextField txtRutaDestino;
    @FXML private Button btnReEscanear;
    @FXML private Button btnSeleccionarTodo;
    @FXML private CheckBox chkBuscarEnSubcarpetas;
    @FXML private CheckBox chkEliminarIsos;
    @FXML private CheckBox chkOmitirUpdate;
    @FXML private Button btnIniciar;
    @FXML private Button btnDetener;

    @FXML private TableView<ArchivoISO> tblArchivos;
    @FXML private TableColumn<ArchivoISO, Boolean> colSeleccionar;
    @FXML private TableColumn<ArchivoISO, String> colNombre;
    @FXML private TableColumn<ArchivoISO, String> colUbicacion;
    @FXML private TableColumn<ArchivoISO, String> colTamano;
    @FXML private TableColumn<ArchivoISO, EstadoExtraccion> colExtraido;

    @FXML private TextArea txtLog;
    @FXML private Label lblArchivosProgreso;
    @FXML private ProgressBar pbArchivos;
    @FXML private Label lblNumIsos;
    @FXML private Label lblArchivoActualProgreso;
    @FXML private ProgressBar pbArchivoActual;
    @FXML private ProgressBar pbIsos;

    private final String RUTA_EXTRACT_XISO = "tools/extract-xiso.exe";
    private ObservableList<ArchivoISO> listaArchivos;
    private Task<Void> extraccionTask;
    private Timeline uiUpdater;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        this.resources = resources;

        DirectoryChooser directoryChooser = new DirectoryChooser();
        btnOrigen.setOnAction(event -> {
            Stage stage = (Stage) btnOrigen.getScene().getWindow();
            directoryChooser.setTitle("Seleccionar carpeta de origen");
            File carpetaSeleccionada = directoryChooser.showDialog(stage);
            if (carpetaSeleccionada != null) {
                String ruta = carpetaSeleccionada.getAbsolutePath();
                txtRutaOrigen.setText(carpetaSeleccionada.getAbsolutePath());
                escanearCarpetaOrigen(ruta);
            }
        });
        btnDestino.setOnAction(event -> {
            Stage stage = (Stage) btnDestino.getScene().getWindow();
            directoryChooser.setTitle("Seleccionar carpeta de destino");
            File carpetaSeleccionada = directoryChooser.showDialog(stage);
            if (carpetaSeleccionada != null) {
                txtRutaDestino.setText(carpetaSeleccionada.getAbsolutePath());
            }
        });
        btnSeleccionarTodo.setOnAction(event -> seleccionarTodo());
        btnReEscanear.setOnAction(event -> {
            if (txtRutaOrigen.getText().isEmpty()){
                txtLog.appendText(resources.getString("log.error.noSourcePath") + "\n");
            }else{
                escanearCarpetaOrigen(txtRutaOrigen.getText());
            }
        });
        btnIniciar.setOnAction(event -> iniciarExtraccion());
        btnDetener.setOnAction(event -> {
            if (extraccionTask != null && extraccionTask.isRunning()) {
                txtLog.appendText(resources.getString("log.processCancelling") + "\n");
                extraccionTask.cancel();
            }
        });

        listaArchivos = FXCollections.observableArrayList();
        colSeleccionar.setCellValueFactory(new PropertyValueFactory<>("seleccionado"));
        colSeleccionar.setCellFactory(CheckBoxTableCell.forTableColumn(colSeleccionar));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colUbicacion.setCellValueFactory(new PropertyValueFactory<>("ubicacion"));
        colTamano.setCellValueFactory(new PropertyValueFactory<>("tamano"));
        colExtraido.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colExtraido.setCellFactory(col -> new TableCell<>() {
            private final Circle circle = new Circle(8);

            @Override
            protected void updateItem(EstadoExtraccion estado, boolean empty) {
                super.updateItem(estado, empty);
                if (empty || estado == null) {
                    setGraphic(null);
                } else {
                    switch (estado) {
                        case COMPLETADO -> circle.setFill(Color.LIMEGREEN);
                        case FALLIDO -> circle.setFill(Color.CRIMSON);
                        default -> circle.setFill(Color.LIGHTGRAY);
                    }
                    setGraphic(circle);
                }
            }
        });
        tblArchivos.setEditable(true);
        tblArchivos.setItems(listaArchivos);

        txtRutaOrigen.setOnAction(event -> {
            String ruta = txtRutaOrigen.getText();

            if (ruta != null && !ruta.trim().isEmpty()) {
                File directorio = new File(ruta);

                if (directorio.isDirectory()) {
                    escanearCarpetaOrigen(ruta);
                } else {
                    txtLog.appendText(String.format(resources.getString("log.error.invalidPath"), ruta) + "\n");
                }
            }
        });
        txtLog.setEditable(false);
    }

    private void seleccionarTodo() {
        if (listaArchivos.isEmpty()) {return;}

        boolean todosSeleccionados = true;
        for (ArchivoISO archivo : listaArchivos) {
            if(!archivo.isSeleccionado()){
                todosSeleccionados = false;
                break;
            }
        }

        boolean nuevoEstado = !todosSeleccionados;
        for (ArchivoISO archivo : listaArchivos) {
            archivo.setSeleccionado(nuevoEstado);
        }

        tblArchivos.refresh();
    }

    private void escanearCarpetaOrigen(String ruta) {
      listaArchivos.clear();
        txtLog.appendText(String.format(resources.getString("log.scanning"), ruta) + "\n");
      File directorio = new File(ruta);
      if (!directorio.exists() || !directorio.isDirectory()) {
          txtLog.appendText(String.format(resources.getString("log.error.invalidPath"), ruta) + "\n");
          return;
      }

      List<ArchivoISO> archivosEncotrados = new ArrayList<>();
      buscarIsos(directorio, archivosEncotrados);
      listaArchivos.addAll(archivosEncotrados);
      txtLog.appendText(String.format(resources.getString("log.scanFinished"), listaArchivos.size()) + "\n");

    }

    private void buscarIsos(File directorio, List<ArchivoISO> listaArchivosOrigen) {
        File[] archivos = directorio.listFiles();
        if (archivos == null) return;

        for (File archivo : archivos) {
            if (archivo.isDirectory() && chkBuscarEnSubcarpetas.isSelected()) {
                txtLog.appendText(String.format(resources.getString("log.searchingIn"), archivo.getName()) + "\n");
                buscarIsos(archivo, listaArchivosOrigen);
            } else if (archivo.isFile() && archivo.getName().toLowerCase().endsWith(".iso")) {
                String nombre = archivo.getName();
                String ubicacion = archivo.getParent();
                String tamano = formatFileSize(archivo.length());
                listaArchivosOrigen.add(new ArchivoISO(nombre, ubicacion, tamano));
            }
        }
    }

    private String formatFileSize(long size) {
        if (size <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
        return new DecimalFormat("#,##0.#").format(size / Math.pow(1024, digitGroups)) + " " + units[digitGroups];
    }

    private int contarArchivosEnISO(ArchivoISO iso, boolean omitirUpdate) throws IOException, InterruptedException {
        String rutaISO = new File(iso.getUbicacion(), iso.getNombre()).getAbsolutePath();
        List<String> comandoListado = List.of(RUTA_EXTRACT_XISO, "-l", rutaISO);
        ProcessBuilder pbListado = new ProcessBuilder(comandoListado);
        Process procesoListado = pbListado.start();

        int conteoNormal = 0;
        int conteoUpdate = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(procesoListado.getInputStream()))) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                linea = linea.trim();
                if (linea.matches(".*\\(\\d+ bytes\\)$")) {
                    if (linea.startsWith("\\$SystemUpdate") || linea.startsWith("\\$SYSTEMUPDATE")) {
                        conteoUpdate++;
                    } else {
                        conteoNormal++;
                    }
                }
            }
        }

        int exitCode = procesoListado.waitFor();
        if (exitCode != 0) {
            String errorMsg = String.format(resources.getString("log.error.cannotParse"), iso.getNombre());
            Platform.runLater(() -> txtLog.appendText(errorMsg + "\n"));
            return -1; // Devolvemos -1 para indicar un error
        }

        if (omitirUpdate) {
            return conteoNormal;
        } else {
            return conteoNormal + conteoUpdate;
        }
    }

    private void iniciarExtraccion() {
        disableButtons(true);
        String carpetaDestino = txtRutaDestino.getText();
        boolean omitirUpdate = chkOmitirUpdate.isSelected();
        List<ArchivoISO> isosSeleccionados = listaArchivos.stream()
                .filter(ArchivoISO::isSeleccionado)
                .toList();

        if (isosSeleccionados.isEmpty()) {
            txtLog.appendText(resources.getString("log.error.noIsoSelected") + "\n");
            return;
        }
        if (carpetaDestino == null || carpetaDestino.trim().isEmpty()) {
            txtLog.appendText(resources.getString("log.error.noDestPath") + "\n");
            return;
        }

        isosSeleccionados.forEach(iso -> iso.setEstado(EstadoExtraccion.PENDIENTE));

        final Queue<String> logQueue = new ConcurrentLinkedQueue<>();
        final AtomicInteger archivosCompletados = new AtomicInteger(0);
        final AtomicInteger porcentajeArchivoActual = new AtomicInteger(0);
        final AtomicInteger totalArchivosDelISO = new AtomicInteger(0);

        uiUpdater = new Timeline(new KeyFrame(Duration.millis(100), event -> {
            logBatch(logQueue);

            int totalEnISO = totalArchivosDelISO.get();
            int completados = archivosCompletados.get();
            lblArchivosProgreso.setText(completados + " / " + totalEnISO);
            if (totalEnISO > 0) {
                pbArchivos.setProgress((double) completados / totalEnISO);
            }

            int porcentaje = porcentajeArchivoActual.get();
            lblArchivoActualProgreso.setText(porcentaje + "%");
            pbArchivoActual.setProgress(porcentaje / 100.0);
        }));
        uiUpdater.setCycleCount(Animation.INDEFINITE);

        extraccionTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                Process proceso = null;

                Platform.runLater(uiUpdater::play);

                final int totalISOS = isosSeleccionados.size();
                boolean ocurrioUnError = false;
                updateMessage("0/" + totalISOS);

                try{
                    for (int i = 0; i < totalISOS; i++) {
                        if (isCancelled()) {
                            updateMessage("Cancelado");
                            break;
                        }
                        ArchivoISO isoSeleccionado = isosSeleccionados.get(i);
                        updateMessage((i + 1) + "/" + totalISOS);

                        int totalArchivosEnISO = contarArchivosEnISO(isoSeleccionado, omitirUpdate);
                        totalArchivosDelISO.set(totalArchivosEnISO);
                        archivosCompletados.set(0);
                        porcentajeArchivoActual.set(0);

                        if (totalArchivosEnISO < 0) {
                            ocurrioUnError = true;
                            isoSeleccionado.setEstado(EstadoExtraccion.FALLIDO);
                            continue;
                        }

                        String rutaISO = new File(isoSeleccionado.getUbicacion(), isoSeleccionado.getNombre()).getAbsolutePath();
                        String nombreOriginal = isoSeleccionado.getNombre().substring(0, isoSeleccionado.getNombre().lastIndexOf('.'));
                        File destino = new File(carpetaDestino, nombreOriginal);

                        if (!destino.exists() && !destino.mkdirs()) {
                            String folderErrorMsg = String.format(resources.getString("log.error.cannotCreateFolder"), destino.getAbsolutePath());
                            logQueue.add(folderErrorMsg);
                            ocurrioUnError = true;
                            isoSeleccionado.setEstado(EstadoExtraccion.FALLIDO);
                            continue;
                        }

                        List<String> comando = new ArrayList<>();
                        comando.add(RUTA_EXTRACT_XISO);
                        comando.add("-d");
                        comando.add(destino.getAbsolutePath());
                        if (omitirUpdate) { comando.add("-s"); }
                        comando.add("-x");
                        comando.add(rutaISO);

                        proceso = new ProcessBuilder(comando).start();

                        Thread stdOutGobbler = new Thread(new StreamGobbler(proceso.getInputStream(), logQueue, archivosCompletados, porcentajeArchivoActual));
                        Thread stdErrGobbler = new Thread(new StreamGobbler(proceso.getErrorStream(), logQueue, archivosCompletados, porcentajeArchivoActual));
                        stdOutGobbler.start();
                        stdErrGobbler.start();

                        int exitCode = proceso.waitFor();
                        stdOutGobbler.join();
                        stdErrGobbler.join();

                        if (exitCode == 0) {
                            isoSeleccionado.setEstado(EstadoExtraccion.COMPLETADO);
                        } else {
                            isoSeleccionado.setEstado(EstadoExtraccion.FALLIDO);
                            ocurrioUnError = true;
                        }
                        updateProgress(i + 1, totalISOS);
                    }
                }finally{
                    if (proceso != null) {
                        proceso.destroyForcibly();
                    }
                }
                if (isCancelled()) {
                    return null;
                }
                if (ocurrioUnError) {
                    throw new Exception("Una o más extracciones fallaron.");
                }
                return null;
            }
        };

        pbIsos.progressProperty().bind(extraccionTask.progressProperty());
        lblNumIsos.textProperty().bind(extraccionTask.messageProperty());

        extraccionTask.setOnSucceeded(e -> {
            uiUpdater.stop();
            processFinalLogQueue(logQueue);
            if (chkEliminarIsos.isSelected()) {
                txtLog.appendText(resources.getString("log.deleting") + "\n");
                for (ArchivoISO iso : isosSeleccionados) {
                    try {
                        File archivoABorrar = new File(iso.getUbicacion(), iso.getNombre());
                        if (archivoABorrar.delete()) {
                            txtLog.appendText(String.format(resources.getString("log.deleteSuccess"), iso.getNombre()) + "\n");
                        } else {
                            txtLog.appendText(String.format(resources.getString("log.deleteError"), iso.getNombre()) + "\n");
                            return;
                        }
                    } catch (SecurityException a) {
                        txtLog.appendText(String.format(resources.getString("log.error.deleteSecurity"), iso.getNombre(), a.getMessage()) + "\n");
                        return;
                    }
                }
                txtLog.appendText(resources.getString("log.deleteFinished") + "\n");
            }
            txtLog.appendText(resources.getString("log.processSuccess") + "\n");
            disableButtons(false);
        });
        extraccionTask.setOnFailed(e -> {
            uiUpdater.stop();
            processFinalLogQueue(logQueue);
            if (extraccionTask.isCancelled()) {
                txtLog.appendText(resources.getString("log.processCancelled") + "\n");
            } else {
                txtLog.appendText(String.format(resources.getString("log.processFailed"), e.getSource().getException().getMessage()) + "\n");
            }
            disableButtons(false);
        });
        new Thread(extraccionTask).start();
    }

    private void logBatch(Queue<String> logQueue) {
        StringBuilder logBatch = new StringBuilder();
        String logLine;
        while ((logLine = logQueue.poll()) != null) {
            logBatch.append("  ").append(logLine).append("\n");
        }
        if (!logBatch.isEmpty()) {
            txtLog.appendText(logBatch.toString());
        }
    }

    private void processFinalLogQueue(Queue<String> logQueue) {
        logBatch(logQueue);
    }

    private void loadLanguage(String lang) {
        if (stage == null) {
            System.err.println("Error: El Stage es nulo. Asegúrate de pasarlo desde la clase Main.");
            return;
        }
        try {
            Locale locale = new Locale(lang);
            ResourceBundle bundle = ResourceBundle.getBundle("cytek.xbox360isoextract.messages", locale);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("mainView.fxml"), bundle);
            Parent root = loader.load();
            Controller nuevoControlador = loader.getController();
            nuevoControlador.setStage(stage);
            Scene scene = new Scene(root);
            scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("style.css")).toExternalForm());
            stage.setScene(scene);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void disableButtons(boolean state){
        btnOrigen.setDisable(state);
        btnDestino.setDisable(state);
        btnReEscanear.setDisable(state);
        btnSeleccionarTodo.setDisable(state);
        btnIniciar.setDisable(state);
    }
}