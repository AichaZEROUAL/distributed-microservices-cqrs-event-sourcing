package ma.uca.orders.analytics;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.streams.StreamsBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class StreamsConfig {

    /** Topics crees au demarrage s'ils n'existent pas (Kafka Streams exige que le topic source existe). */
    @Bean
    public NewTopic ordersTopic() {
        return TopicBuilder.name(OrderStatsTopology.ORDERS_TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic analyticsTopic() {
        return TopicBuilder.name(OrderStatsTopology.ANALYTICS_TOPIC).partitions(1).replicas(1).build();
    }

    /** Branche la topologie sur le StreamsBuilder fourni par Spring Kafka. */
    @Autowired
    public void buildTopology(StreamsBuilder builder, ObjectMapper mapper, AnalyticsRegistry registry) {
        new OrderStatsTopology(mapper, registry::publish).build(builder);
    }
}
