package com.ait.examen.api.got.driver.repository;

import com.ait.examen.api.got.driver.entity.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface IDriverRepository extends JpaRepository<Driver, UUID> {

    boolean existsByLicenseNumber(String licenseNumber);

    List<Driver> findByActiveTrueOrderByNameAsc();
}
