package com.ait.examen.api.got.assignment.controller;

import com.ait.examen.api.got.assignment.dto.AssignDriverRequest;
import com.ait.examen.api.got.assignment.dto.AssignmentFileResponse;
import com.ait.examen.api.got.assignment.dto.AssignmentResponse;
import com.ait.examen.api.got.assignment.dto.StoredFile;
import com.ait.examen.api.got.assignment.entity.FileCategory;
import com.ait.examen.api.got.assignment.service.IAssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/orders/{orderId}/assignment")
@Tag(name = "Asignación de órdenes")
public class AssignmentController {

    private final IAssignmentService assignmentService;

    @PutMapping
    @Operation(summary = "Asignar un conductor activo a una orden en CREATED (idempotente)")
    public AssignmentResponse assignDriver(@PathVariable UUID orderId,
                                           @Valid @RequestBody AssignDriverRequest request) {
        return assignmentService.assignDriver(orderId, request.driverId());
    }

    @GetMapping
    @Operation(summary = "Consultar la asignación y sus archivos")
    public AssignmentResponse getAssignment(@PathVariable UUID orderId) {
        return assignmentService.getAssignment(orderId);
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Agregar un archivo PDF a la asignación")
    public ResponseEntity<AssignmentFileResponse> addDocument(@PathVariable UUID orderId,
                                                              @RequestPart("file") MultipartFile file) {
        return created(orderId, assignmentService.addFile(orderId, FileCategory.DOCUMENT, file));
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Agregar una imagen (.png, .jpg) a la asignación")
    public ResponseEntity<AssignmentFileResponse> addImage(@PathVariable UUID orderId,
                                                           @RequestPart("file") MultipartFile file) {
        return created(orderId, assignmentService.addFile(orderId, FileCategory.IMAGE, file));
    }

    @GetMapping("/files/{fileId}")
    @Operation(summary = "Descargar un archivo de la asignación")
    public ResponseEntity<Resource> download(@PathVariable UUID orderId, @PathVariable UUID fileId) {
        StoredFile file = assignmentService.loadFile(orderId, fileId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.filename(), StandardCharsets.UTF_8).build().toString())
                .body(file.content());
    }

    private static ResponseEntity<AssignmentFileResponse> created(UUID orderId, AssignmentFileResponse file) {
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/orders/{orderId}/assignment/files/{fileId}")
                .buildAndExpand(orderId, file.id()).toUri();
        return ResponseEntity.created(location).body(file);
    }
}
