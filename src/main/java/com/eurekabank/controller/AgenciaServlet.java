package com.eurekabank.controller;

import com.eurekabank.service.AgenciaDTO;
import com.eurekabank.service.AgenciaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * Servicio REST con las agencias activas y con coordenadas válidas, en JSON.
 * GET /api/agencias  (información pública: no requiere sesión)
 */
@WebServlet("/api/agencias")
public class AgenciaServlet extends HttpServlet {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final AgenciaService agenciaService = new AgenciaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");

        try {
            List<AgenciaDTO> agencias = agenciaService.obtenerAgenciasDisponibles().stream()
                .map(AgenciaDTO::de)
                .toList();
            JSON.writeValue(response.getWriter(), agencias);
        } catch (RuntimeException e) {
            getServletContext().log("Error al consultar agencias", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\":\"No fue posible consultar las agencias\"}");
        }
    }
}
