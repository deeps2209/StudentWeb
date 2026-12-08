# Student Record Management System (Java OOP)

A lightweight full-stack web application built with pure Java (`com.sun.net.httpserver.HttpServer`) demonstrating Object-Oriented Programming (encapsulation, repository pattern, and RESTful JSON serialization) without external frameworks.

## Features
- **OOP Architecture:** `Student` entity model and thread-safe `StudentRepository` (`ConcurrentHashMap`).
- **Full CRUD Operations:** Add, view, edit, search, and delete student records via a browser UI.

## Run Locally
```bash
javac StudentWebApp.java
java StudentWebApp
