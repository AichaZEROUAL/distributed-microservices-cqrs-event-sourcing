package ma.uca.orders.analytics;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;

/** Serde Kafka Streams base sur Jackson (sans en-tetes de type, donc sans liste de packages de confiance). */
final class JsonSerdes {

    private JsonSerdes() {
    }

    static <T> Serde<T> of(ObjectMapper mapper, Class<T> type) {
        return Serdes.serdeFrom(
                (topic, value) -> {
                    try {
                        return value == null ? null : mapper.writeValueAsBytes(value);
                    } catch (Exception e) {
                        throw new SerializationException("Serialisation impossible : " + type.getSimpleName(), e);
                    }
                },
                (topic, bytes) -> {
                    try {
                        return bytes == null ? null : mapper.readValue(bytes, type);
                    } catch (Exception e) {
                        throw new SerializationException("Deserialisation impossible : " + type.getSimpleName(), e);
                    }
                });
    }
}
