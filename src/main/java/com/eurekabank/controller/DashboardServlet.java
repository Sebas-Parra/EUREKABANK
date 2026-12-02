package com.eurekabank.controller;
import com.eurekabank.service.ClienteService;
import com.eurekabank.service.CuentaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {
    private final ClienteService clientes=new ClienteService();
    private final CuentaService cuentas=new CuentaService();
    private final com.eurekabank.service.QRService qrService=new com.eurekabank.service.QRService();
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        Long clienteId=(Long)req.getSession(false).getAttribute("clienteId");
        try {
            req.setAttribute("cliente",clientes.obtenerPorId(clienteId));
            req.setAttribute("cuentas",cuentas.listarPorCliente(clienteId));
            if(SesionUtil.esAdmin(req)) req.setAttribute("codigosQR",qrService.listarVigentes());
            req.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(req,res);
        } catch(RuntimeException e) {
            getServletContext().log("No se pudo cargar el panel del cliente",e);
            res.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,"No se pudieron cargar los datos bancarios.");
        }
    }
}
