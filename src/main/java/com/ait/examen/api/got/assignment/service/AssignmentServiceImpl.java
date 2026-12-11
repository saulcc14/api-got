package com.ait.examen.api.got.assignment.service;

import com.ait.examen.api.got.assignment.dto.AssignmentFileResponse;
import com.ait.examen.api.got.assignment.dto.AssignmentResponse;
import com.ait.examen.api.got.assignment.dto.StoredFile;
import com.ait.examen.api.got.assignment.entity.AssignmentFile;
import com.ait.examen.api.got.assignment.entity.FileCategory;
import com.ait.examen.api.got.assignment.entity.FileKind;
import com.ait.examen.api.got.assignment.mapper.AssignmentMapper;
import com.ait.examen.api.got.assignment.repository.IAssignmentFileRepository;
import com.ait.examen.api.got.assignment.storage.IFileStorage;
import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.driver.entity.Driver;
import com.ait.examen.api.got.driver.repository.IDriverRepository;
import com.ait.examen.api.got.order.entity.TransportOrder;
import com.ait.examen.api.got.order.repository.IOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssignmentServiceImpl implements IAssignmentService {

    private static final int MAX_FILENAME_LENGTH = 255;

    private final IOrderRepository orderRepository;
    private final IDriverRepository driverRepository;
    private final IAssignmentFileRepository fileRepository;
    private final IFileStorage fileStorage;
    private final AssignmentMapper assignmentMapper;
    private final Clock clock;

    @Override
    @Transactional
    public AssignmentResponse assignDriver(UUID orderId, UUID driverId) {
        TransportOrder order = getOrder(orderId);
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ApiException(ErrorCode.DRIVER_NOT_FOUND, "No existe el conductor " + driverId));
        order.assignDriver(driver, Instant.now(clock));
        log.atInfo()
                .addKeyValue("orderId", orderId)
                .addKeyValue("driverId", driverId)
                .log("Conductor asignado a la orden");
        return assignmentMapper.toResponse(order, fileRepository.findByTransportOrder_IdOrderByCreatedAtAsc(orderId));
    }

    @Override
    @Transactional(readOnly = true)
    public AssignmentResponse getAssignment(UUID orderId) {
        TransportOrder order = getOrder(orderId);
        order.requireAssignment();
        return assignmentMapper.toResponse(order, fileRepository.findByTransportOrder_IdOrderByCreatedAtAsc(orderId));
    }

    @Override
    @Transactional
    public AssignmentFileResponse addFile(UUID orderId, FileCategory category, MultipartFile file) {
        TransportOrder order = getOrder(orderId);
        order.requireAssignment();
        byte[] content = readContent(file);
        FileKind kind = FileKind.detect(content)
                .filter(detected -> detected.category() == category)
                .orElseThrow(() -> new ApiException(ErrorCode.UNSUPPORTED_FILE_TYPE, expectedFormats(category)));

        String key = fileStorage.store(orderId, kind, content);
        AssignmentFile saved;
        try {
            saved = fileRepository.saveAndFlush(
                    AssignmentFile.create(order, kind, safeFilename(file.getOriginalFilename(), kind), content.length, key));
        } catch (RuntimeException e) {
            fileStorage.delete(key); // sin metadatos el archivo quedaría huérfano
            throw e;
        }
        log.atInfo()
                .addKeyValue("orderId", orderId)
                .addKeyValue("fileId", saved.getId())
                .addKeyValue("contentType", kind.contentType())
                .addKeyValue("sizeBytes", content.length)
                .log("Archivo agregado a la asignación");
        return assignmentMapper.toFileResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public StoredFile loadFile(UUID orderId, UUID fileId) {
        AssignmentFile file = fileRepository.findByIdAndTransportOrder_Id(fileId, orderId)
                .orElseThrow(() -> new ApiException(ErrorCode.FILE_NOT_FOUND,
                        "No existe el archivo %s en la orden %s".formatted(fileId, orderId)));
        return new StoredFile(fileStorage.load(file.getStorageKey()), file.getContentType(),
                file.getOriginalFilename(), file.getSizeBytes());
    }

    private TransportOrder getOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(ErrorCode.ORDER_NOT_FOUND, "No existe la orden " + orderId));
    }

    private static byte[] readContent(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(ErrorCode.EMPTY_FILE, "El archivo está vacío");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new ApiException(ErrorCode.FILE_STORAGE_ERROR, "No se pudo leer el archivo recibido", e);
        }
    }

    private static String expectedFormats(FileCategory category) {
        List<String> accepted = Arrays.stream(FileKind.values())
                .filter(kind -> kind.category() == category)
                .map(FileKind::contentType)
                .toList();
        return "El contenido no corresponde a un formato aceptado: " + accepted;
    }

    /** Conserva solo el nombre (sin ruta) y lo acota al tamaño de la columna. */
    static String safeFilename(String original, FileKind kind) {
        String name = original == null ? "" : StringUtils.getFilename(original.replace('\\', '/'));
        if (!StringUtils.hasText(name)) {
            return "archivo." + kind.extension();
        }
        name = name.strip();
        return name.length() <= MAX_FILENAME_LENGTH ? name : name.substring(name.length() - MAX_FILENAME_LENGTH);
    }
}
