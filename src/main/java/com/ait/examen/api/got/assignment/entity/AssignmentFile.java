package com.ait.examen.api.got.assignment.entity;

import com.ait.examen.api.got.order.entity.TransportOrder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Metadatos de un archivo (PDF o imagen) adjunto a la asignación de una orden.
 * El contenido vive en el almacenamiento de archivos bajo {@code storageKey}.
 */
@Getter
@Entity
@Table(name = "assignment_file")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AssignmentFile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private TransportOrder transportOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FileCategory category;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "storage_key", nullable = false, unique = true, length = 300)
    private String storageKey;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static AssignmentFile create(TransportOrder order, FileKind kind, String originalFilename,
                                        long sizeBytes, String storageKey) {
        AssignmentFile file = new AssignmentFile();
        file.transportOrder = order;
        file.category = kind.category();
        file.contentType = kind.contentType();
        file.originalFilename = originalFilename;
        file.sizeBytes = sizeBytes;
        file.storageKey = storageKey;
        return file;
    }
}
