package com.daw.adoptauncompanero.dtos;

import java.util.List;

public class LoginResponse {

    private String token;
    private String email;
    private List<String> roles;
    private String rol;

    public LoginResponse() {
    }

    public LoginResponse(String token, String email, List<String> roles) {
        this.token = token;
        this.email = email;
        this.roles = roles;
        this.rol = roles != null && roles.contains("ROLE_ADMIN") ? "ADMIN" : "CLIENTE";
    }

    public String getToken() {
        return token;
    }

    public String getEmail() {
        return email;
    }

    public List<String> getRoles() {
        return roles;
    }

    public String getRol() {
        return rol;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
        this.rol = roles != null && roles.contains("ROLE_ADMIN") ? "ADMIN" : "CLIENTE";
    }

    public void setRol(String rol) {
        this.rol = rol;
    }
}