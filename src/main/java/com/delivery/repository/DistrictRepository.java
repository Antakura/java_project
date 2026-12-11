package com.delivery.repository;

import com.delivery.model.District;

import java.util.Set;

public interface DistrictRepository extends Repository<District> {

    Set<Long> findNeighborIds(long districtId);
}
