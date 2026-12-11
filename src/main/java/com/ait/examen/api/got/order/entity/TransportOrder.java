package com.ait.examen.api.got.order.entity;

import com.ait.examen.api.got.common.exception.ApiException;
import com.ait.examen.api.got.common.exception.ErrorCode;
import com.ait.examen.api.got.driver.entity.Driver;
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
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Orden de transporte ("Order" del examen; se llama así porque ORDER es palabra reservada en SQL).
 * Sin setters: el estado solo cambia mediante las reglas de negocio de esta clase.
 */
@Getter
@Entity
@Table(name = "transport_order")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TransportOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, length = 200)
    private String origin;

    @Column(nullable = false, length = 200)
    private String destination;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private Driver driver;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    public static TransportOrder create(String origin, String destination) {
        TransportOrder order = new TransportOrder();
        order.origin = origin;
        order.destination = destination;
        order.status = OrderStatus.CREATED;
        return order;
    }

    public void changeStatus(OrderStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new ApiException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "No se puede pasar de %s a %s; permitidos: %s".formatted(status, target, status.nextStates()));
        }
        if (target == OrderStatus.IN_TRANSIT && driver == null) {
            throw new ApiException(ErrorCode.DRIVER_REQUIRED,
                    "La orden necesita un conductor asignado para pasar a IN_TRANSIT");
        }
        this.status = target;
    }

    public void assignDriver(Driver newDriver, Instant now) {
        if (status != OrderStatus.CREATED) {
            throw new ApiException(ErrorCode.ORDER_NOT_ASSIGNABLE,
                    "Solo se puede asignar conductor a órdenes en CREATED; estado actual: " + status);
        }
        if (!newDriver.isActive()) {
            throw new ApiException(ErrorCode.DRIVER_INACTIVE,
                    "El conductor %s no está activo".formatted(newDriver.getId()));
        }
        if (isCurrentDriver(newDriver)) {
            return; // idempotente: repetir la misma asignación no la modifica
        }
        this.driver = newDriver;
        this.assignedAt = now;
    }

    private boolean isCurrentDriver(Driver candidate) {
        return driver == candidate
                || (driver != null && candidate.getId() != null && candidate.getId().equals(driver.getId()));
    }

    public void requireAssignment() {
        if (driver == null) {
            throw new ApiException(ErrorCode.ASSIGNMENT_REQUIRED,
                    "La orden %s no tiene conductor asignado".formatted(id));
        }
    }
}
