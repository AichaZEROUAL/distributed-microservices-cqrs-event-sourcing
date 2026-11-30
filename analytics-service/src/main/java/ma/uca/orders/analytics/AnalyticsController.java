package ma.uca.orders.analytics;

import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsRegistry registry;

    public AnalyticsController(AnalyticsRegistry registry) {
        this.registry = registry;
    }

    /** Les dernieres fenetres de 5 secondes (la plus recente en premier). */
    @GetMapping("/windows")
    public List<WindowResult> windows() {
        return registry.latest();
    }

    /** Flux temps reel (Server-Sent Events) : une ligne "window" a chaque mise a jour d'une fenetre. */
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return registry.subscribe();
    }
}
