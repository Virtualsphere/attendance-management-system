package com.virtualsphere.attendance.backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The one reader at the door (single row): its secret token is the last part of the auto-mode URL. */
@Entity
@Table(name = "door_reader")
@Getter
@Setter
@NoArgsConstructor
public class DoorReader {

    public static final long ID = 1;

    @Id
    private Long id = ID;

    @Column(nullable = false, length = 64)
    private String token;
}
