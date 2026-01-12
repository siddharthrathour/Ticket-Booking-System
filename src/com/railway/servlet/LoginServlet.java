package com.railway.servlet;

import com.railway.dao.UserDAO;
import com.railway.model.User;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private UserDAO userDAO;

    public void init() {
        userDAO = new UserDAO();
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String role = request.getParameter("role"); // "USER" or "ADMIN"

        User user = userDAO.loginUser(username, password, role);

        if (user != null) {
            HttpSession session = request.getSession();
            session.setAttribute("user", user);

            if ("ADMIN".equals(role)) {
                response.sendRedirect("admin_dashboard.html"); // We might change this to a Servlet/JSP later
            } else {
                response.sendRedirect("user_dashboard.html");
            }
        } else {
            if ("ADMIN".equals(role)) {
                response.sendRedirect("admin_login.html?error=invalid_credentials");
            } else {
                response.sendRedirect("user_login.html?error=invalid_credentials");
            }
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("user") != null) {
            User user = (User) session.getAttribute("user");
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");

            // Manually building simple JSON to avoid external dependencies if possible,
            // or we could use Gson/Jackson if available. Since it's simple, manual is fine.
            StringBuilder json = new StringBuilder();
            json.append("{");
            json.append("\"username\": \"").append(user.getUsername()).append("\",");
            json.append("\"role\": \"").append(user.getRole()).append("\",");
            if ("ADMIN".equals(user.getRole())) {
                json.append("\"empId\": \"").append(user.getEmpId() != null ? user.getEmpId() : "").append("\"");
            } else {
                json.append("\"identityNo\": \"").append(user.getIdentityNo() != null ? user.getIdentityNo() : "")
                        .append("\"");
            }
            json.append("}");

            response.getWriter().write(json.toString());
        } else {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }
}
