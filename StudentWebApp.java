import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class StudentWebApp {

    // 1. OOP Model Class
    static class Student {
        private String id;
        private String name;
        private String course;
        private double gpa;

        public Student(String id, String name, String course, double gpa) {
            this.id = id;
            this.name = name;
            this.course = course;
            this.gpa = gpa;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getCourse() { return course; }
        public void setCourse(String course) { this.course = course; }

        public double getGpa() { return gpa; }
        public void setGpa(double gpa) { this.gpa = gpa; }

        public String toJson() {
            return String.format(
                "{\"id\":\"%s\",\"name\":\"%s\",\"course\":\"%s\",\"gpa\":%.2f}",
                escape(id), escape(name), escape(course), gpa
            );
        }

        private String escape(String s) {
            return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
        }
    }

    // 2. OOP Object Manager / Repository
    static class StudentRepository {
        private final Map<String, Student> studentMap = new ConcurrentHashMap<>();

        public StudentRepository() {
            // Seed initial Student objects
            save(new Student("S101", "Aarav Sharma", "Computer Science", 9.1));
            save(new Student("S102", "Diya Nair", "Electronics & Comm.", 8.7));
            save(new Student("S103", "Rohan Kulkarni", "Information Science", 8.4));
        }

        public Collection<Student> findAll() {
            return studentMap.values();
        }

        public void save(Student student) {
            studentMap.put(student.getId(), student);
        }

        public boolean delete(String id) {
            return studentMap.remove(id) != null;
        }
    }

    private static final StudentRepository repository = new StudentRepository();

    // 3. Embedded Web Server & REST Controller
    public static void main(String[] args) throws IOException {
        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Route 1: Serve Frontend UI
        server.createContext("/", exchange -> {
            if ("GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 200, "text/html; charset=UTF-8", getHtmlPage());
            } else {
                sendResponse(exchange, 405, "text/plain", "Method Not Allowed");
            }
        });

        // Route 2: REST API for Student Objects
        server.createContext("/api/students", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if ("GET".equals(method)) {
                String jsonArray = repository.findAll().stream()
                        .map(Student::toJson)
                        .collect(Collectors.joining(",", "[", "]"));
                sendResponse(exchange, 200, "application/json", jsonArray);

            } else if ("POST".equals(method)) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Student s = parseStudentJson(body);
                if (s != null && !s.getId().isBlank()) {
                    repository.save(s);
                    sendResponse(exchange, 201, "application/json", s.toJson());
                } else {
                    sendResponse(exchange, 400, "application/json", "{\"error\":\"Invalid Student Data\"}");
                }

            } else if ("DELETE".equals(method)) {
                String[] parts = path.split("/");
                if (parts.length == 4) {
                    boolean removed = repository.delete(parts[3]);
                    sendResponse(exchange, removed ? 200 : 404, "application/json", "{\"deleted\":" + removed + "}");
                } else {
                    sendResponse(exchange, 400, "application/json", "{\"error\":\"Missing ID\"}");
                }
            } else {
                sendResponse(exchange, 405, "text/plain", "Method Not Allowed");
            }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("Server running at http://localhost:" + port);
    }

    private static void sendResponse(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Student parseStudentJson(String json) {
        String id = extractJsonField(json, "id");
        String name = extractJsonField(json, "name");
        String course = extractJsonField(json, "course");
        String gpaStr = extractJsonField(json, "gpa");
        try {
            double gpa = Double.parseDouble(gpaStr);
            return new Student(id, name, course, gpa);
        } catch (Exception e) {
            return null;
        }
    }

    private static String extractJsonField(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + key + "\"\\s*:\\s*\"?([^\",}]+)\"?");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    // 4. Web Frontend (HTML + CSS + Fetch API)
    private static String getHtmlPage() {
        return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>Student Record Management (Java OOP)</title>
            <style>
                body { font-family: 'Segoe UI', sans-serif; background: #f4f6f9; margin: 0; padding: 30px; color: #222; }
                .container { max-width: 900px; margin: auto; background: #fff; padding: 25px; border-radius: 10px; box-shadow: 0 4px 12px rgba(0,0,0,0.08); }
                h2 { margin-top: 0; color: #1a365d; }
                .form-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 12px; margin-bottom: 16px; }
                input { padding: 10px; border: 1px solid #cbd5e1; border-radius: 6px; font-size: 14px; }
                button { padding: 10px 16px; border: none; border-radius: 6px; cursor: pointer; font-weight: 600; }
                .btn-save { background: #2563eb; color: #fff; }
                .btn-save:hover { background: #1d4ed8; }
                .btn-edit { background: #eab308; color: #000; margin-right: 6px; padding: 6px 10px; }
                .btn-del { background: #dc2626; color: #fff; padding: 6px 10px; }
                .search-bar { width: 100%; box-sizing: border-box; margin-bottom: 15px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { text-align: left; padding: 12px; border-bottom: 1px solid #e2e8f0; }
                th { background: #f8fafc; color: #475569; }
            </style>
        </head>
        <body>
            <div class="container">
                <h2>Student Record Management System</h2>
                <form id="studentForm" class="form-grid">
                    <input type="text" id="id" placeholder="Student ID (e.g., S104)" required>
                    <input type="text" id="name" placeholder="Full Name" required>
                    <input type="text" id="course" placeholder="Course / Branch" required>
                    <input type="number" id="gpa" step="0.01" min="0" max="10" placeholder="CGPA (0 - 10)" required>
                    <button type="submit" class="btn-save">Save Student</button>
                </form>

                <input type="text" id="search" class="search-bar" placeholder="Search by ID, Name, or Course..." onkeyup="filterTable()">

                <table>
                    <thead>
                        <tr>
                            <th>ID</th>
                            <th>Name</th>
                            <th>Course</th>
                            <th>CGPA</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody id="tableBody"></tbody>
                </table>
            </div>

            <script>
                let students = [];

                async function loadStudents() {
                    const res = await fetch('/api/students');
                    students = await res.json();
                    renderTable(students);
                }

                function renderTable(data) {
                    const tbody = document.getElementById('tableBody');
                    tbody.innerHTML = data.map(s => `
                        <tr>
                            <td><strong>${s.id}</strong></td>
                            <td>${s.name}</td>
                            <td>${s.course}</td>
                            <td>${s.gpa.toFixed(2)}</td>
                            <td>
                                <button class="btn-edit" onclick="editStudent('${s.id}')">Edit</button>
                                <button class="btn-del" onclick="deleteStudent('${s.id}')">Delete</button>
                            </td>
                        </tr>
                    `).join('');
                }

                document.getElementById('studentForm').addEventListener('submit', async (e) => {
                    e.preventDefault();
                    const payload = {
                        id: document.getElementById('id').value.trim(),
                        name: document.getElementById('name').value.trim(),
                        course: document.getElementById('course').value.trim(),
                        gpa: parseFloat(document.getElementById('gpa').value)
                    };
                    await fetch('/api/students', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify(payload)
                    });
                    e.target.reset();
                    loadStudents();
                });

                function editStudent(id) {
                    const s = students.find(item => item.id === id);
                    if (!s) return;
                    document.getElementById('id').value = s.id;
                    document.getElementById('name').value = s.name;
                    document.getElementById('course').value = s.course;
                    document.getElementById('gpa').value = s.gpa;
                }

                async function deleteStudent(id) {
                    await fetch('/api/students/' + encodeURIComponent(id), { method: 'DELETE' });
                    loadStudents();
                }

                function filterTable() {
                    const q = document.getElementById('search').value.toLowerCase();
                    const filtered = students.filter(s =>
                        s.id.toLowerCase().includes(q) ||
                        s.name.toLowerCase().includes(q) ||
                        s.course.toLowerCase().includes(q)
                    );
                    renderTable(filtered);
                }

                loadStudents();
            </script>
        </body>
        </html>
        """;
    }
}