package com.mlconf.adapters.out.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "conference_extra_scan")
public class ExtraScanJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "package_id", nullable = false, length = 80)
    private String packageId;

    protected ExtraScanJpaEntity() {
    }

    public ExtraScanJpaEntity(UUID sessionId, String packageId) {
        this.sessionId = sessionId;
        this.packageId = packageId;
    }

    public String getPackageId() {
        return packageId;
    }
}
