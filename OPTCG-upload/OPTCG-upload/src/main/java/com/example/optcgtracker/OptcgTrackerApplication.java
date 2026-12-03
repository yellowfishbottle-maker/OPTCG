package com.example.optcgtracker;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

@SpringBootApplication
public class OptcgTrackerApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext ctx = new SpringApplicationBuilder(OptcgTrackerApplication.class)
                .headless(false)
                .run(args);

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new MainWindow(ctx.getBean(TrackerService.class), ctx.getBean(DeckCatalog.class)).setVisible(true);
        });
    }
}
