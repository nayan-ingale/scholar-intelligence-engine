package com.leap.sie.entity;

import com.leap.sie.common.Ids;
import com.leap.sie.common.enums.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "counsellor")
@Getter
@Setter
@NoArgsConstructor
public class Counsellor {

    @Id
    private String id;

    private String name;

    private String email;

    /** COUNSELLOR or FINANCE_COUNSELLOR. */
    @Enumerated(EnumType.STRING)
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id")
    private Manager manager;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
