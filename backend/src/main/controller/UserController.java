package com.example.backend.controller;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    @PostMapping
    public ResponseEntity<String> createUser() {
        return ResponseEntity.ok("POST: User created successfully");
    }

    @GetMapping
    public ResponseEntity<String> getAllUser() {
        return ResponseEntity.ok("GET: User retrieved successfully");
    }

    GetMapping("/{id}")

    public ResponseEntity<String> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok("GET: User with ID " + id + " retrieved successfully");
    }

    @PutMapping("/{id}")
    public ResponseEntity<String> updateUser(@PathVariable Long id) {
        return ResponseEntity.ok("PUT: User with ID " + id + " updated successfully")
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteUser(@PathVariable Long id) {
        return ResponseEntity.ok("DELETE: User with ID " + id + " deleted successfully");
    }
}