package com.ait.examen.api.got.driver.service;

import com.ait.examen.api.got.driver.dto.CreateDriverRequest;
import com.ait.examen.api.got.driver.dto.DriverResponse;

import java.util.List;

public interface IDriverService {

    DriverResponse create(CreateDriverRequest request);

    List<DriverResponse> findActive();
}
