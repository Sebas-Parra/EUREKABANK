package com.eurekabank.controller;
import com.eurekabank.model.Usuario;
import com.eurekabank.service.AutenticacionService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private final AutenticacionService autenticacion=new AutenticacionService();
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        HttpSession session=req.getSession(false);
        if(session!=null && session.getAttribute("clienteId")!=null) { res.sendRedirect(req.getContextPath()+"/dashboard"); return; }
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req,res);
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        req.setCharacterEncoding("UTF-8");
        Usuario usuario=autenticacion.autenticar(req.getParameter("username"),req.getParameter("password")).orElse(null);
        if(usuario==null) {
            req.setAttribute("error","Usuario o contraseña incorrectos.");
            req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req,res); return;
        }
        HttpSession previous=req.getSession(false); if(previous!=null) previous.invalidate();
        HttpSession session=req.getSession(true);
        session.setAttribute("clienteId",usuario.getCliente().getIdCliente());
        session.setAttribute("username",usuario.getUsername());
        session.setAttribute("rol",usuario.getRol());
        session.setMaxInactiveInterval(30*60);
        res.sendRedirect(req.getContextPath()+"/dashboard");
    }
}
