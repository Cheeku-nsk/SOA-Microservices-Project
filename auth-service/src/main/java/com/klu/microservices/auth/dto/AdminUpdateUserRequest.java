package com.klu.microservices.auth.dto;

import jakarta.validation.constraints.Size;

public class AdminUpdateUserRequest {

    private String name;
    private String role;
    private String status;

    @Size(min = 6, message = "Password must be at least 6 characters long")
    private String password;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
