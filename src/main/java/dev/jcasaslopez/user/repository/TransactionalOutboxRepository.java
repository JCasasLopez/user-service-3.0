package dev.jcasaslopez.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import dev.jcasaslopez.user.entity.NotificationOutbox;

public interface TransactionalOutboxRepository extends JpaRepository<NotificationOutbox, Long> {

}
