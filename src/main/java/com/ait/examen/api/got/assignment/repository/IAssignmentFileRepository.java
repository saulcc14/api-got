package com.ait.examen.api.got.assignment.repository;

import com.ait.examen.api.got.assignment.entity.AssignmentFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IAssignmentFileRepository extends JpaRepository<AssignmentFile, UUID> {

    List<AssignmentFile> findByOrder_IdOrderByCreatedAtAsc(UUID orderId);

    Optional<AssignmentFile> findByIdAndOrder_Id(UUID id, UUID orderId);
}
