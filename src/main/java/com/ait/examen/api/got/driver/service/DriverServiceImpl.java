package com.ait.examen.api.got.driver.service;

import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.driver.dto.CreateDriverRequest;
import com.ait.examen.api.got.driver.dto.DriverResponse;
import com.ait.examen.api.got.driver.entity.Driver;
import com.ait.examen.api.got.driver.mapper.DriverMapper;
import com.ait.examen.api.got.driver.repository.IDriverRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriverServiceImpl implements IDriverService {

    private final IDriverRepository driverRepository;
    private final DriverMapper driverMapper;

    @Override
    @Transactional
    public DriverResponse create(CreateDriverRequest request) {
        String licenseNumber = request.licenseNumber().strip();
        if (driverRepository.existsByLicenseNumber(licenseNumber)) {
            throw new ApiException(ErrorCode.DUPLICATE_LICENSE,
                    "Ya existe un conductor con la licencia " + licenseNumber);
        }
        boolean active = request.active() == null || request.active();
        Driver driver = driverRepository.save(Driver.create(request.name().strip(), licenseNumber, active));
        log.atInfo()
                .addKeyValue("driverId", driver.getId())
                .addKeyValue("active", active)
                .log("Conductor creado");
        return driverMapper.toResponse(driver);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DriverResponse> findActive() {
        return driverRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(driverMapper::toResponse)
                .toList();
    }
}
