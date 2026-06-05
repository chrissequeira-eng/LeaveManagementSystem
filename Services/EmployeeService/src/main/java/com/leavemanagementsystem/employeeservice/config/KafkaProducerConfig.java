package com.leavemanagementsystem.employeeservice.config;

import com.leavemanagementsystem.employeeservice.dto.EmployeeCreatedEvent;
import com.leavemanagementsystem.employeeservice.dto.ManagerChangedEvent;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaProducerConfig {

    @Bean
    public ProducerFactory<String, EmployeeCreatedEvent> employeeCreatedProducerFactory(KafkaProperties kafkaProperties) {
        return new DefaultKafkaProducerFactory<>(producerProps(kafkaProperties));
    }

    @Bean
    public KafkaTemplate<String, EmployeeCreatedEvent> employeeCreatedKafkaTemplate(
            ProducerFactory<String, EmployeeCreatedEvent> employeeCreatedProducerFactory
    ) {
        return new KafkaTemplate<>(employeeCreatedProducerFactory);
    }

    @Bean
    public ProducerFactory<String, ManagerChangedEvent> managerChangedProducerFactory(KafkaProperties kafkaProperties) {
        return new DefaultKafkaProducerFactory<>(producerProps(kafkaProperties));
    }

    @Bean
    public KafkaTemplate<String, ManagerChangedEvent> managerChangedKafkaTemplate(
            ProducerFactory<String, ManagerChangedEvent> managerChangedProducerFactory
    ) {
        return new KafkaTemplate<>(managerChangedProducerFactory);
    }

    private static Map<String, Object> producerProps(KafkaProperties kafkaProperties) {
        Map<String, Object> props = new HashMap<>(kafkaProperties.buildProducerProperties());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        return props;
    }
}
