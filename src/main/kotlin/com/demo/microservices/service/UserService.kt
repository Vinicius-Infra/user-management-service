package com.demo.microservices.service

import com.demo.microservices.model.User
import com.demo.microservices.repository.UserRepository
import com.demo.microservices.exception.UserNotFoundException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate

@Service
class UserService(
    private val repository: UserRepository,
    @Value("\${api.audit.url:http://localhost:8083/audit/log}")
    private val auditApiUrl: String = "http://localhost:8083/audit/log"
) {

    companion object {
        private val log = LoggerFactory.getLogger(UserService::class.java)
    }

    fun findAll(): List<User> = repository.findAll()

    fun findById(id: Long): User =
        repository.findById(id).orElseThrow {
            UserNotFoundException("User not found with id $id")
        }

    fun save(user: User): User {
        val isNew = user.id == null
        val saved = repository.save(user)
        log.info("Usuário salvo: id={}, novo={}", saved.id, isNew)

        // CREATE é auditado via Kafka (UserController -> KafkaProducerService).
        // UPDATE ainda usa HTTP até a migração completa para eventos.
        if (!isNew) {
            sendToAudit(saved, "UPDATE")
        }
        return saved
    }

    fun delete(id: Long) {
        val userToDelete = findById(id)
        repository.deleteById(id)
        sendToAudit(userToDelete, "DELETE")
    }

    private fun sendToAudit(user: User, operation: String) {
        try {
            val restTemplate = RestTemplate()
            val payload = mapOf(
                "userId" to user.id,
                "userName" to user.name,
                "operation" to operation
            )

            restTemplate.postForObject(auditApiUrl, payload, Map::class.java)
            log.info("Auditoria enviada: operation={}, userId={}", operation, user.id)
        } catch (e: Exception) {
            log.warn("Falha ao enviar auditoria para {}: {}", auditApiUrl, e.message)
        }
    }
}
