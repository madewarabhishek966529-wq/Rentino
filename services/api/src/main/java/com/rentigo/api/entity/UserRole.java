package com.rentigo.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "user_roles")
@Getter
@Setter
public class UserRole {

    @EmbeddedId
    private UserRoleId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId")
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", insertable = false, updatable = false, nullable = false)
    private Role role;

    public enum Role {
        CUSTOMER, OWNER, ADMIN
    }

    @Getter
    @Setter
    @Embeddable
    public static class UserRoleId implements Serializable {
        @Column(name = "user_id")
        private UUID userId;

        @Enumerated(EnumType.STRING)
        @Column(name = "role")
        private Role role;

        public UserRoleId() {}

        public UserRoleId(UUID userId, Role role) {
            this.userId = userId;
            this.role = role;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof UserRoleId that)) return false;
            return Objects.equals(userId, that.userId) && role == that.role;
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, role);
        }
    }
}
