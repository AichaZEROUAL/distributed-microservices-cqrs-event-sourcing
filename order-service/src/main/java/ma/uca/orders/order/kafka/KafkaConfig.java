package ma.uca.orders.order.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.axonframework.config.Configuration;
import org.axonframework.config.EventProcessingConfigurer;
import org.axonframework.eventhandling.TrackingEventProcessorConfiguration;
import org.axonframework.messaging.StreamableMessageSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@org.springframework.context.annotation.Configuration
public class KafkaConfig {

    /** Topic des commandes (cree au demarrage s'il n'existe pas). */
    @Bean
    public NewTopic ordersTopic() {
        return TopicBuilder.name(OrderKafkaPublisher.ORDERS_TOPIC).partitions(1).replicas(1).build();
    }

    /**
     * Le publisher Kafka demarre a la FIN de l'Event Store : seules les commandes passees a partir de maintenant
     * sont publiees (les anciennes commandes ne sont pas rejouees vers Kafka).
     */
    @Autowired
    public void configureKafkaPublisher(EventProcessingConfigurer configurer) {
        configurer.registerTrackingEventProcessor(
                OrderKafkaPublisher.PROCESSING_GROUP,
                Configuration::eventStore,
                c -> TrackingEventProcessorConfiguration.forSingleThreadedProcessing()
                        .andInitialTrackingToken(StreamableMessageSource::createHeadToken));
    }
}
