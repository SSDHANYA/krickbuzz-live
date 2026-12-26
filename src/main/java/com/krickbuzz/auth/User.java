package com.krickbuzz.auth;

import jakarta.persistence.*;

@Entity
@Table(name = "users")          // "user" is a reserved word in Postgres
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(unique = true, nullable = false)
    public String email;

    public String passwordHash; // BCrypt hash, never the password
    public String name;
    public String role;         // "fan" or "admin"
    public String token;        // sent back as a Bearer token
}
