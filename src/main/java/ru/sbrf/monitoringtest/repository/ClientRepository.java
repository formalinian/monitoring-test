package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.card.Client;

import java.util.UUID;

public interface ClientRepository extends JpaRepository<Client, UUID> {
}
