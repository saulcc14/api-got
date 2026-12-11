package com.ait.examen.api.got.assignment.service;

import com.ait.examen.api.got.assignment.dto.AssignmentFileResponse;
import com.ait.examen.api.got.assignment.dto.AssignmentResponse;
import com.ait.examen.api.got.assignment.dto.StoredFile;
import com.ait.examen.api.got.assignment.entity.FileCategory;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface IAssignmentService {

    AssignmentResponse assignDriver(UUID orderId, UUID driverId);

    AssignmentResponse getAssignment(UUID orderId);

    AssignmentFileResponse addFile(UUID orderId, FileCategory category, MultipartFile file);

    StoredFile loadFile(UUID orderId, UUID fileId);
}
