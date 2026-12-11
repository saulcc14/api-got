package com.ait.examen.api.got.driver.service;

import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.driver.dto.CreateDriverRequest;
import com.ait.examen.api.got.driver.dto.DriverResponse;
import com.ait.examen.api.got.driver.entity.Driver;
import com.ait.examen.api.got.driver.mapper.DriverMapperImpl;
import com.ait.examen.api.got.driver.repository.IDriverRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverServiceImplTest {

    @Mock
    private IDriverRepository driverRepository;

    private DriverServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DriverServiceImpl(driverRepository, new DriverMapperImpl());
    }

    @Test
    void creaUnConductorActivoPorDefectoYNormalizaLosTextos() {
        when(driverRepository.existsByLicenseNumber("LIC-100")).thenReturn(false);
        when(driverRepository.save(any(Driver.class))).thenAnswer(inv -> inv.getArgument(0));

        DriverResponse response = service.create(new CreateDriverRequest("  Ana López ", " LIC-100 ", null));

        ArgumentCaptor<Driver> saved = ArgumentCaptor.forClass(Driver.class);
        verify(driverRepository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Ana López");
        assertThat(saved.getValue().getLicenseNumber()).isEqualTo("LIC-100");
        assertThat(saved.getValue().isActive()).isTrue();
        assertThat(response.name()).isEqualTo("Ana López");
        assertThat(response.active()).isTrue();
    }

    @Test
    void respetaActiveFalse() {
        when(driverRepository.existsByLicenseNumber("LIC-101")).thenReturn(false);
        when(driverRepository.save(any(Driver.class))).thenAnswer(inv -> inv.getArgument(0));

        DriverResponse response = service.create(new CreateDriverRequest("Luis", "LIC-101", false));

        assertThat(response.active()).isFalse();
    }

    @Test
    void rechazaUnaLicenciaDuplicada() {
        when(driverRepository.existsByLicenseNumber("LIC-100")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CreateDriverRequest("Ana", "LIC-100", true)))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_LICENSE);
        verify(driverRepository, never()).save(any());
    }

    @Test
    void listaSoloLosConductoresActivos() {
        when(driverRepository.findByActiveTrueOrderByNameAsc())
                .thenReturn(List.of(Driver.create("Ana", "LIC-1", true), Driver.create("Beto", "LIC-2", true)));

        List<DriverResponse> drivers = service.findActive();

        assertThat(drivers).extracting(DriverResponse::name).containsExactly("Ana", "Beto");
    }
}
