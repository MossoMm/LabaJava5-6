package PartyModel;

import WareHouse.ServerApp;
import WareHouse.WarehouseService;
import javafx.application.Application;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

public class Launcher {
    private static ConfigurableApplicationContext springContext;

    public static ConfigurableApplicationContext getSpringContext() {
        return springContext;
    }

    public static void main(String[] args) {
        springContext = new SpringApplicationBuilder(ServerApp.class).run();
        Application.launch(GUI.GUI.class, args);
    }
}