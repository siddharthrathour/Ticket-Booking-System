package com.railway.servlet;

import com.railway.dao.UserDAO;
import com.railway.model.User;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/RegisterServlet")
public class RegisterServlet extends HttpServlet {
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

        // Basic validation
        if (username == null || password == null || role == null) {
            response.sendRedirect("user_register.html?error=missing_fields");
            return;
        }

        if (userDAO.isUsernameTaken(username)) {
            if ("ADMIN".equals(role)) {
                response.sendRedirect("admin_register.html?error=username_taken");
            } else {
                response.sendRedirect("user_register.html?error=username_taken");
            }
            return;
        }

        User newUser = new User();
        newUser.setUsername(username);
        newUser.setPassword(password); // In production, hash this!
        newUser.setRole(role);

        if ("ADMIN".equals(role)) {
            String empId = request.getParameter("empId");
            newUser.setEmpId(empId);
        } else {
            String identityNo = request.getParameter("identityNo");
            newUser.setIdentityNo(identityNo);
        }

        String errorMessage = userDAO.registerUser(newUser);

        if (errorMessage == null) {
            if ("ADMIN".equals(role)) {
                response.sendRedirect("admin_login.html?success=registered");
            } else {
                response.sendRedirect("user_login.html?success=registered");
            }
        } else {
            // URL Encode error message lightly (replace spaces)
            String encodedError = errorMessage.replace(" ", "%20");
            if ("ADMIN".equals(role)) {
                response.sendRedirect("admin_register.html?error=db_error&msg=" + encodedError);
            } else {
                response.sendRedirect("user_register.html?error=db_error&msg=" + encodedError);
            }
        }
    }
}
