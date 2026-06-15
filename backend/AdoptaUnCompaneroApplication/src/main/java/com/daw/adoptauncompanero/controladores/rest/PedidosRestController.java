package com.daw.adoptauncompanero.controladores.rest;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.dtos.PedidoDTO;
import com.daw.adoptauncompanero.entities.PedidoEntity;
import com.daw.adoptauncompanero.servicio.interfaces.PedidoService;

@RestController
@RequestMapping("/api/pedidos")
@CrossOrigin
public class PedidosRestController {

    // 1. Declaramos la variable como final (Es correcto y seguro)
    private final PedidoService pedidoService;

    // 2. CREAMOS EL CONSTRUCTOR MANUALMENTE
    // Spring Boot verá este constructor y le pasará el PedidoService automáticamente (Autowired)
    public PedidosRestController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    public PedidoEntity crear(
            @RequestBody PedidoDTO dto,
            Authentication auth
    ) {
        return pedidoService.crearPedido(dto, auth);
    }

    @GetMapping("/mis-pedidos")
    public List<PedidoEntity> mis(
            Authentication auth
    ) {
        return pedidoService.misPedidos(auth);
    }

    @GetMapping("/admin")
    public List<PedidoEntity> admin() {
        return pedidoService.todos();
    }
}