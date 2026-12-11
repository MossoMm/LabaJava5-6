import client.HttpClient;
import client.ClientGUI;
import javafx.application.Application;
import javafx.stage.Stage;


public class Launcher extends Application {
    @Override
    public void start(Stage stage) {
        String serverUrl = System.getProperty("server.url", "http://localhost:8080");
        HttpClient apiClient = new HttpClient(serverUrl);
        ClientGUI gui = new ClientGUI(apiClient, stage);
        gui.start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}