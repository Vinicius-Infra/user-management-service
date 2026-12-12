package com.demo.microservices.service

import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Service

@Service
class KafkaProducerService(private val kafkaTemplate: KafkaTemplate<String, String>) {

    companion object {
        private const val TOPIC = "audit-log-topic"
        private val log = LoggerFactory.getLogger(KafkaProducerService::class.java)
    }

    fun sendLog(message: String) {
        kafkaTemplate.send(TOPIC, message).whenComplete { result, ex ->
            if (ex != null) {
                log.error("Falha ao publicar evento no tópico {}: {}", TOPIC, ex.message)
            } else {
                log.info(
                    "Evento publicado: topic={}, partition={}, offset={}",
                    TOPIC, result.recordMetadata.partition(), result.recordMetadata.offset()
                )
            }
        }
    }
}
