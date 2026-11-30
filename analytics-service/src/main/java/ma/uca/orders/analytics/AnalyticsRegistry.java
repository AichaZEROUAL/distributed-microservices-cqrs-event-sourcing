package ma.uca.orders.analytics;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Garde en memoire les dernieres fenetres calculees par Kafka Streams et les diffuse en direct (Server-Sent Events)
 * a tous les clients connectes (page du tableau de bord, futur frontend).
 */
@Component
public class AnalyticsRegistry {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsRegistry.class);
    private static final int MAX_WINDOWS = 60;

    private final ObjectMapper mapper;
    private final ConcurrentSkipListMap<Instant, WindowResult> windows = new ConcurrentSkipListMap<>();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public AnalyticsRegistry(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /** Appele par Kafka Streams a chaque mise a jour d'une fenetre. */
    public void publish(WindowResult result) {
        windows.put(result.windowStart(), result);
        while (windows.size() > MAX_WINDOWS) {
            windows.pollFirstEntry();
        }
        for (SseEmitter emitter : emitters) {
            send(emitter, result);
        }
    }

    /** Les fenetres connues, de la plus recente a la plus ancienne. */
    public List<WindowResult> latest() {
        return windows.descendingMap().values().stream().toList();
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        // a la connexion : l'historique recent (de la plus ancienne a la plus recente)
        for (Map.Entry<Instant, WindowResult> entry : windows.entrySet()) {
            send(emitter, entry.getValue());
        }
        return emitter;
    }

    private void send(SseEmitter emitter, WindowResult result) {
        try {
            emitter.send(SseEmitter.event().name("window").data(mapper.writeValueAsString(result)));
        } catch (IOException e) {
            emitters.remove(emitter);
            log.debug("Client SSE deconnecte");
        }
    }
}
