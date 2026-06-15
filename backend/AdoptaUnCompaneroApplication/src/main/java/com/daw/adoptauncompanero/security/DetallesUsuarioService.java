package com.daw.adoptauncompanero.security;

import java.util.HashSet;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import com.daw.adoptauncompanero.entities.UsuarioEntity;
import com.daw.adoptauncompanero.entities.UsuarioRolEntity;
import com.daw.adoptauncompanero.repositorios.UsuarioRepository;

@Service
public class DetallesUsuarioService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(DetallesUsuarioService.class);

    private final UsuarioRepository usuarioRepository;

    public DetallesUsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        UsuarioEntity user = usuarioRepository.findByEmail(email);

        if (user == null) {
            throw new UsernameNotFoundException("Usuario no encontrado: " + email);
        }

        Set<GrantedAuthority> authorities = new HashSet<>();

        if (user.getUsuarioRoles() != null) {
            for (UsuarioRolEntity ur : user.getUsuarioRoles()) {

                if (ur == null || ur.getRol() == null) {
                    continue;
                }

                String role = ur.getRol().getNombre();

                if (role == null || role.isBlank()) {
                    continue;
                }

                role = role.trim().toUpperCase();

                if (!role.startsWith("ROLE_")) {
                    role = "ROLE_" + role;
                }

                authorities.add(new SimpleGrantedAuthority(role));
            }
        }

        log.debug("Usuario cargado para Spring Security: {} roles={}", user.getEmail(), authorities);

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                authorities
        );
    }
}