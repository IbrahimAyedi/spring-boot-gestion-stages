package tn.iit.gestionstages.config;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty("gestion-stages.stop-file")
class ManagedShutdown {
    private final Path stopFile;

    ManagedShutdown(@Value("${gestion-stages.stop-file}") String stopFile) {
        this.stopFile = Path.of(stopFile);
    }

    @EventListener
    void awaitStopRequest(ApplicationReadyEvent event) {
        ConfigurableApplicationContext context = event.getApplicationContext();
        Thread watcher = new Thread(() -> {
            try {
                while (context.isActive()) {
                    if (Files.isRegularFile(stopFile)) {
                        context.close();
                        return;
                    }
                    Thread.sleep(500);
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }, "gestion-stages-shutdown");
        watcher.setDaemon(true);
        watcher.start();
    }
}
