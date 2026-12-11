package com.delivery.repository;

import com.delivery.model.Courier;

import java.util.Optional;

public interface CourierRepository extends Repository<Courier> {

    Optional<Courier> findByIdUser(long userId);
}
