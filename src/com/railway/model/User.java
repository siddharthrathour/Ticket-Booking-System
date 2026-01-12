package com.railway.model;

public class User {
    private int id;
    private String username;
    private String password;
    private String role; // "USER" or "ADMIN"
    private String empId; // Only for Admins
    private String identityNo; // Only for Users

    public User() {
    }

    public User(String username, String password, String role, String empId) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.empId = empId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getEmpId() {
        return empId;
    }

    public void setEmpId(String empId) {
        this.empId = empId;
    }

    public String getIdentityNo() {
        return identityNo;
    }

    public void setIdentityNo(String identityNo) {
        this.identityNo = identityNo;
    }
}
