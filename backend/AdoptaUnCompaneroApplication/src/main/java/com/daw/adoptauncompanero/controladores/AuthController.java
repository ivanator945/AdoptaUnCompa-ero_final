package com.daw.adoptauncompanero.controladores;

import java.util.List;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.dtos.LoginRequest;
import com.daw.adoptauncompanero.dtos.LoginResponse;
import com.daw.adoptauncompanero.security.DetallesUsuarioService;
import com.daw.adoptauncompanero.security.JwtService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final DetallesUsuarioService detallesUsuarioService;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            DetallesUsuarioService detallesUsuarioService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.detallesUsuarioService = detallesUsuarioService;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {

        String email = request.getEmail() == null
                ? ""
                : request.getEmail().trim().toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.getPassword())
        );

        UserDetails user = detallesUsuarioService.loadUserByUsername(email);
        String token = jwtService.generateToken(user);

        List<String> roles = user.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return new LoginResponse(token, email, roles);
    }
}