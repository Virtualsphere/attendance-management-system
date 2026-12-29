package com.virtualsphere.attendance.backend.model;

public enum Role {
    /** Registers employees, corrects attendance and changes settings. */
    ADMIN,
    /** Sees and exports everything but changes nothing (e.g. the company boss). */
    VIEWER
}
