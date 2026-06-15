package com.daw.adoptauncompanero.servicio.interfaces;

import java.util.List;

import com.daw.adoptauncompanero.dtos.CrearPedidoRequest;
import com.daw.adoptauncompanero.dtos.PedidoDTO;

public interface TiendaPedidoService {

    PedidoDTO crearPedido(
            String emailUsuario,
            CrearPedidoRequest request
    );

    List<PedidoDTO> misPedidos(
            String emailUsuario
    );
}