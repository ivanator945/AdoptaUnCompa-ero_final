package com.daw.adoptauncompanero.controladores;

/*
 * CONTROLADOR DESACTIVADO
 *
 * La tienda nueva funciona desde:
 *
 * com.daw.adoptauncompanero.controladores.rest.TiendaRestController
 *
 * Motivo:
 * Este controlador viejo duplicaba la ruta:
 *
 * GET /api/tienda/productos
 *
 * con TiendaRestController#productos().
 *
 * Además tenía:
 *
 * private final TiendaService tiendaService = null;
 *
 * lo que provocaría NullPointerException.
 *
 * No pongas aquí @Controller, @RestController, @RequestMapping,
 * @GetMapping ni @PostMapping.
 */
public class TiendaController {
}