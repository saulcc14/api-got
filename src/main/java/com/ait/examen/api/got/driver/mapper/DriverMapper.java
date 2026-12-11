package com.ait.examen.api.got.driver.mapper;

import com.ait.examen.api.got.driver.dto.DriverResponse;
import com.ait.examen.api.got.driver.entity.Driver;
import org.mapstruct.Mapper;

@Mapper
public interface DriverMapper {

    DriverResponse toResponse(Driver driver);
}
