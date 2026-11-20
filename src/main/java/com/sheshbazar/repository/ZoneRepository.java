package com.sheshbazar.repository;

import com.sheshbazar.model.Zone;

import java.util.List;

public interface ZoneRepository extends Repository<Zone> {
    List<Zone> findAll();
}
