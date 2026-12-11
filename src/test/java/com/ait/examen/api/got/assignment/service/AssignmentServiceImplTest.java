package com.ait.examen.api.got.assignment.service;

import com.ait.examen.api.got.assignment.dto.AssignmentFileResponse;
import com.ait.examen.api.got.assignment.dto.AssignmentResponse;
import com.ait.examen.api.got.assignment.entity.AssignmentFile;
import com.ait.examen.api.got.assignment.entity.FileCategory;
import com.ait.examen.api.got.assignment.entity.FileKind;
import com.ait.examen.api.got.assignment.mapper.AssignmentMapperImpl;
import com.ait.examen.api.got.assignment.repository.IAssignmentFileRepository;
import com.ait.examen.api.got.assignment.storage.IFileStorage;
import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.driver.entity.Driver;
import com.ait.examen.api.got.driver.mapper.DriverMapperImpl;
import com.ait.examen.api.got.driver.repository.IDriverRepository;
import com.ait.examen.api.got.order.entity.TransportOrder;
import com.ait.examen.api.got.order.repository.IOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-03-01T12:00:00Z");
    private static final UUID ORDER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID DRIVER_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final byte[] PDF = "%PDF-1.4 contenido".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};

    @Mock
    private IOrderRepository orderRepository;
    @Mock
    private IDriverRepository driverRepository;
    @Mock
    private IAssignmentFileRepository fileRepository;
    @Mock
    private IFileStorage fileStorage;

    private AssignmentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AssignmentServiceImpl(orderRepository, driverRepository, fileRepository, fileStorage,
                new AssignmentMapperImpl(new DriverMapperImpl()), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private TransportOrder assignedOrder() {
        TransportOrder order = TransportOrder.create("CDMX", "Puebla");
        order.assignDriver(Driver.create("Ana", "LIC-1", true), NOW.minusSeconds(60));
        return order;
    }

    @Test
    void asignaUnConductorActivoConLaHoraDelReloj() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(TransportOrder.create("CDMX", "Puebla")));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(Driver.create("Ana", "LIC-1", true)));

        AssignmentResponse response = service.assignDriver(ORDER_ID, DRIVER_ID);

        assertThat(response.driver().name()).isEqualTo("Ana");
        assertThat(response.assignedAt()).isEqualTo(NOW);
        assertThat(response.files()).isEmpty();
    }

    @Test
    void rechazaUnConductorInexistente() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(TransportOrder.create("CDMX", "Puebla")));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignDriver(ORDER_ID, DRIVER_ID))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DRIVER_NOT_FOUND);
    }

    @Test
    void rechazaUnConductorInactivo() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(TransportOrder.create("CDMX", "Puebla")));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(Driver.create("Ana", "LIC-1", false)));

        assertThatThrownBy(() -> service.assignDriver(ORDER_ID, DRIVER_ID))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DRIVER_INACTIVE);
    }

    @Test
    void guardaUnPdfComoDocumentoConSuTipoReal() {
        TransportOrder order = assignedOrder();
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(fileStorage.store(ORDER_ID, FileKind.PDF, PDF)).thenReturn("key-1");
        when(fileRepository.saveAndFlush(any(AssignmentFile.class))).thenAnswer(inv -> inv.getArgument(0));
        MockMultipartFile upload = new MockMultipartFile("file", "C:\\fakepath\\guia.pdf", "application/octet-stream", PDF);

        AssignmentFileResponse response = service.addFile(ORDER_ID, FileCategory.DOCUMENT, upload);

        assertThat(response.category()).isEqualTo(FileCategory.DOCUMENT);
        assertThat(response.contentType()).isEqualTo("application/pdf");
        assertThat(response.originalFilename()).isEqualTo("guia.pdf");
        assertThat(response.sizeBytes()).isEqualTo(PDF.length);
        ArgumentCaptor<AssignmentFile> saved = ArgumentCaptor.forClass(AssignmentFile.class);
        verify(fileRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getStorageKey()).isEqualTo("key-1");
        assertThat(saved.getValue().getTransportOrder()).isSameAs(order);
    }

    @Test
    void rechazaUnaImagenEnElEndpointDeDocumentos() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(assignedOrder()));
        MockMultipartFile upload = new MockMultipartFile("file", "foto.pdf", "application/pdf", PNG);

        assertThatThrownBy(() -> service.addFile(ORDER_ID, FileCategory.DOCUMENT, upload))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.UNSUPPORTED_FILE_TYPE);
        verifyNoInteractions(fileStorage);
    }

    @Test
    void aceptaPngComoImagen() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(assignedOrder()));
        when(fileStorage.store(ORDER_ID, FileKind.PNG, PNG)).thenReturn("key-2");
        when(fileRepository.saveAndFlush(any(AssignmentFile.class))).thenAnswer(inv -> inv.getArgument(0));

        AssignmentFileResponse response = service.addFile(ORDER_ID, FileCategory.IMAGE,
                new MockMultipartFile("file", "evidencia.png", "image/png", PNG));

        assertThat(response.contentType()).isEqualTo("image/png");
    }

    @Test
    void exigeConductorAsignadoParaAdjuntar() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(TransportOrder.create("CDMX", "Puebla")));

        assertThatThrownBy(() -> service.addFile(ORDER_ID, FileCategory.DOCUMENT,
                new MockMultipartFile("file", "guia.pdf", "application/pdf", PDF)))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ASSIGNMENT_REQUIRED);
        verifyNoInteractions(fileStorage);
    }

    @Test
    void rechazaUnArchivoVacio() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(assignedOrder()));

        assertThatThrownBy(() -> service.addFile(ORDER_ID, FileCategory.DOCUMENT,
                new MockMultipartFile("file", "vacio.pdf", "application/pdf", new byte[0])))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPTY_FILE);
    }

    @Test
    void borraElArchivoSiNoSePuedenGuardarLosMetadatos() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(assignedOrder()));
        when(fileStorage.store(ORDER_ID, FileKind.PDF, PDF)).thenReturn("key-3");
        when(fileRepository.saveAndFlush(any(AssignmentFile.class)))
                .thenThrow(new DataIntegrityViolationException("falla"));

        assertThatThrownBy(() -> service.addFile(ORDER_ID, FileCategory.DOCUMENT,
                new MockMultipartFile("file", "guia.pdf", "application/pdf", PDF)))
                .isInstanceOf(DataIntegrityViolationException.class);
        verify(fileStorage).delete("key-3");
    }

    @Test
    void noDescargaUnArchivoDeOtraOrden() {
        UUID fileId = UUID.randomUUID();
        when(fileRepository.findByIdAndTransportOrder_Id(fileId, ORDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadFile(ORDER_ID, fileId))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_NOT_FOUND);
        verify(fileStorage, never()).load(any());
    }
}
