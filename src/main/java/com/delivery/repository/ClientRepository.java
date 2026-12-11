package com.delivery.repository;

import com.delivery.model.Client;

import java.util.Optional;

public interface ClientRepository extends Repository<Client> {

    Optional<Client> findByIdUser(long userId);
}
