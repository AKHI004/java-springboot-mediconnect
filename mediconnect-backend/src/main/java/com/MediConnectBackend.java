package com.mediconnect.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.Map;
import java.util.HashMap;

// --- 1. THE MAIN APPLICATION ENTRY POINT ---
// @SpringBootApplication automatically configures Spring Boot features.
@SpringBootApplication
public class MediConnectBackend {

    public static void main(String[] args) {
        // This command starts the web server (usually on http://localhost:8080)
        SpringApplication.run(MediConnectBackend.class, args);
    }
}

// --- 2. DATA MODELS (POJOs - Plain Old Java Objects) ---
// These classes define the structure of data sent/received as JSON.

class LoginRequest {
    private String email;
    private String password;
    // Getters and Setters are required by Spring to map JSON keys to Java fields
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public void setEmail(String email) { this.email = email; }
    public void setPassword(String password) { this.password = password; }
}

class UserProfile {
    private String name;
    private String role; // Used by frontend for redirection
    private String id;   // Used to retrieve role-specific data (e.g., doctor's appointments)

    public UserProfile(String id, String name, String role) {
        this.id = id;
        this.name = name;
        this.role = role;
    }
    // Getters for sending profile back to client
    public String getId() { return id; }
    public String getName() { return name; }
    public String getRole() { return role; }
}

class Appointment {
    private String id;
    private String patientName;
    private String doctorId;
    private String doctorName;
    private String date;
    private String time;
    private String type; // e.g., "In-Person", "Online"
    private String reason;
    private String status; // e.g., "Confirmed", "Completed"

    // Constructor used when retrieving mock data
    public Appointment(String id, String patientName, String doctorId, String doctorName, String date, String time, String type, String reason, String status) {
        this.id = id; this.patientName = patientName; this.doctorId = doctorId; this.doctorName = doctorName; this.date = date; this.time = time; this.type = type; this.reason = reason; this.status = status;
    }
    // Default constructor is required by Spring to map JSON requests
    public Appointment() {}
    
    // Getters and Setters (essential for Spring to serialize/deserialize data)
    public String getId() { return id; }
    public String getPatientName() { return patientName; }
    public String getDoctorId() { return doctorId; }
    public String getDoctorName() { return doctorName; }
    public String getDate() { return date; }
    public String getTime() { return time; }
    public String getType() { return type; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    
    public void setPatientName(String patientName) { this.patientName = patientName; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
    public void setDate(String date) { this.date = date; }
    public void setTime(String time) { this.time = time; }
    public void setType(String type) { this.type = type; }
    public void setReason(String reason) { this.reason = reason; }
    public void setStatus(String status) { this.status = status; }
}


// --- 3. THE API CONTROLLER (THE "RECEPTIONIST") ---
@RestController
// @CrossOrigin is CRITICAL for development: it allows any frontend (*) to talk to this server.
@CrossOrigin(origins = "*") 
@RequestMapping("/api") // All endpoints start with /api
class DemoController {

    // --- Mock User/Role Data (Simulates a users table in a database) ---
    private final Map<String, UserProfile> mockUsers = new HashMap<>() {{
        // Key: Email, Value: UserProfile(ID, Name, Role)
        put("patient@demo.com", new UserProfile("P67890", "Priya Sharma", "patient"));
        put("doctor@demo.com", new UserProfile("dr-jain", "Dr. Akshat Jain", "doctor"));
        put("admin@demo.com", new UserProfile("A001", "System Administrator", "admin"));
    }};
    
    // --- Mock Appointment Data (Simulates an appointments table) ---
    private final List<Appointment> appointments = new ArrayList<>(Arrays.asList(
        // Patient Dashboard Data (Priya Sharma: ID P67890)
        new Appointment("A001", "Priya Sharma", "dr-jain", "Dr. Akshat Jain", "2024-03-15", "2:00 PM", "In-Person", "Routine checkup.", "Confirmed"),
        new Appointment("A002", "Priya Sharma", "dr-khare", "Dr. Akshita Khare", "2024-03-20", "10:30 AM", "Online", "Follow up on previous diagnosis.", "Confirmed"),
        
        // Doctor Dashboard Data (Dr. Akshat Jain: ID dr-jain - appointments for today 2024-03-14)
        new Appointment("A003", "Rohit Verma", "dr-jain", "Dr. Akshat Jain", "2024-03-14", "9:00 AM", "Online", "Routine checkup.", "Confirmed"),
        new Appointment("A004", "Aditi Singh", "dr-jain", "Dr. Akshat Jain", "2024-03-14", "10:00 AM", "In-Person", "New consultation for chest pain.", "Confirmed"),
        
        // Admin View Data
        new Appointment("A005", "Karan Mehta", "dr-mishra", "Dr. Aditya Mishra", "2024-03-25", "3:00 PM", "In-Person", "Headache and dizziness.", "Pending")
    ));
    
    // --- 4. ENDPOINTS FOR FRONTEND COMMUNICATION ---

    // 4.1. ADMIN/HEALTH CHECK (GET /api/status)
    // Used by the Admin dashboard to check server health.
    @GetMapping("/status")
    public String getStatus() {
        return "MediConnect Backend is running successfully on port 8080. Data ready: " + appointments.size() + " appointments.";
    }

    // 4.2. LOGIN (POST /api/login)
    // This endpoint handles authentication and role assignment.
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        UserProfile user = mockUsers.get(loginRequest.getEmail());

        // Simple mock check: if email exists AND password is "password"
        if (user != null && loginRequest.getPassword().equals("password")) {
            // Return the full profile including the role and ID for the frontend to use.
            return ResponseEntity.ok(user);
        }

        // Return HTTP 401 Unauthorized for a failed login
        return new ResponseEntity<>("Invalid credentials", HttpStatus.UNAUTHORIZED);
    }
    
    // 4.3. PATIENT DATA RETRIEVAL (GET /api/appointments/patient/{patientId})
    // Used by the Patient Dashboard to show their upcoming appointments.
    @GetMapping("/appointments/patient/{patientId}")
    public List<Appointment> getAppointmentsForPatient(@PathVariable String patientId) {
        // Filters the mock list to return only appointments belonging to this patient ID
        List<Appointment> patientAppointments = new ArrayList<>();
        for (Appointment appt : appointments) {
            // NOTE: In a real app, we would look up the patient ID associated with the booking. 
            // Here, we simulate by checking the patient's name for mock user "Priya Sharma"
            if (appt.getPatientName().equals("Priya Sharma")) {
                 patientAppointments.add(appt);
            }
        }
        return patientAppointments;
    }

    // 4.4. DOCTOR DATA RETRIEVAL (GET /api/appointments/doctor/{doctorId})
    // Used by the Doctor Dashboard to show their daily schedule.
    @GetMapping("/appointments/doctor/{doctorId}")
    public List<Appointment> getAppointmentsForDoctor(@PathVariable String doctorId) {
        // Filters the mock list to return appointments assigned to the doctor's ID
        List<Appointment> doctorAppointments = new ArrayList<>();
        for (Appointment appt : appointments) {
            if (appt.getDoctorId().equals(doctorId) && appt.getDate().equals("2024-03-14")) {
                 doctorAppointments.add(appt);
            }
        }
        return doctorAppointments;
    }
    
    // 4.5. NEW APPOINTMENT CREATION (POST /api/appointments)
    // Used by the Patient Booking page to save a new request.
    @PostMapping("/appointments")
    public ResponseEntity<Appointment> createAppointment(@RequestBody Appointment newAppointment) {
        // In a real app, many fields would come from the frontend form.
        // We simulate setting the ID and default status.
        String newId = "A" + (appointments.size() + 1);
        newAppointment.setId(newId);
        newAppointment.setStatus("Pending"); 
        
        appointments.add(newAppointment);
        System.out.println("New Appointment booked: " + newId + " for " + newAppointment.getPatientName());
        
        // Return HTTP 201 Created and the new object
        return new ResponseEntity<>(newAppointment, HttpStatus.CREATED);
    }
}
