package com.ait.examen.api.got.driver.controller;

import com.ait.examen.api.got.driver.dto.CreateDriverRequest;
import com.ait.examen.api.got.driver.dto.DriverResponse;
import com.ait.examen.api.got.driver.service.IDriverService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/drivers")
@Tag(name = "Conductores")
public class DriverController {

    private final IDriverService driverService;

    @PostMapping
    @Operation(summary = "Crear un conductor")
    public ResponseEntity<DriverResponse> create(@Valid @RequestBody CreateDriverRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(driverService.create(request));
    }

    @GetMapping
    @Operation(summary = "Listar los conductores activos")
    public List<DriverResponse> findActive() {
        return driverService.findActive();
    }
}
