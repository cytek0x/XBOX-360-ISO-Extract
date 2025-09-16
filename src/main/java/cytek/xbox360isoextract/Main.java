package cytek.xbox360isoextract;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;

public class Main extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        Locale locale = new Locale("es");
        ResourceBundle bundle = ResourceBundle.getBundle("cytek.xbox360isoextract.messages", locale);

        FXMLLoader fxmlLoader = new FXMLLoader(Main.class.getResource("mainView.fxml"), bundle);
        Parent root = fxmlLoader.load();
        Controller controller = fxmlLoader.getController();
        controller.setStage(stage);

        Scene scene = new Scene(root, 1100, 720);

        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("style.css")).toExternalForm());

        stage.setTitle("Xbox 360 ISO Extract");
        stage.getIcons().add(new Image(
                Objects.requireNonNull(getClass().getResourceAsStream("icon.png"))
        ));
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}