package com.corebancario.clientes.infrastructure.adapter.out.mensajeria;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
class MensajeriaConfig {

    @Bean
    NewTopic topicEventosClientes(@Value("${corebancario.eventos.topic-clientes}") String topic) {
        return TopicBuilder.name(topic).build();
    }
}
