import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

public class WebPortal {

    private static final Object DATA_LOCK = new Object();
    private static final Map<String, SessionUser> SESSIONS = new ConcurrentHashMap<String, SessionUser>();
    private static volatile HttpServer serverInstance = null;
    private static volatile java.util.concurrent.ExecutorService serverExecutor = null;

    private static final List<String> SEMINAR_ROOMS = Collections.singletonList("SR 1");
    private static final List<String> BLDG1_SMART_ROOMS = Arrays.asList(
        "LH 111", "LH 112", "LH 113",
        "LH 121", "LH 122", "LH 123",
        "LH 131", "LH 132", "LH 133"
    );
    private static final List<String> BLDG2_ROOMS = Arrays.asList(
        "LH 231", "LH 232", "LH 233", "LH 234", "LH 235", "LH 236"
    );
    private static final List<String> LAB_ROOMS = Arrays.asList(
        "LB 1", "LB 2", "LB 3", "LB 4", "LB 5", "LB 6", "LB 7",
        "LB 8", "LB 9", "LB 10", "LB 11", "LB 12", "LB 13", "LB 14"
    );
    private static final List<String> ALL_ROOMS = buildAllRooms();

    private static List<String> buildAllRooms() {
        List<String> list = new ArrayList<String>();
        list.addAll(SEMINAR_ROOMS);
        list.addAll(BLDG1_SMART_ROOMS);
        list.addAll(BLDG2_ROOMS);
        list.addAll(LAB_ROOMS);
        return Collections.unmodifiableList(list);
    }

    private static final class SessionUser {
        final String role;
        final String email;
        final String password;

        SessionUser(String role, String email, String password) {
            this.role = role;
            this.email = email;
            this.password = password;
        }
    }

    public static void main(String[] args) throws Exception {
        int port = 8080;
        if (args != null && args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
            }
        }
        startServer(port);
        System.out.println("Classroom Booking Web Portal listening on http://localhost:" + port);
    }

    public static void startAsync(final int port) {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    startServer(port);
                } catch (Exception e) {
                    System.err.println("WebPortal notice (" + port + "): " + e.getMessage());
                }
            }
        }, "cbs-web-portal");
        t.setDaemon(true);
        t.start();
    }

    public static synchronized HttpServer startServer(int port) throws Exception {
        if (serverInstance != null) {
            return serverInstance;
        }
        ensureInitialized();
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 64);
        server.createContext("/api/", new ApiHandler());
        server.createContext("/images/", new ImageHandler());
        server.createContext("/", new StaticHandler());
        serverExecutor = Executors.newFixedThreadPool(8);
        server.setExecutor(serverExecutor);
        server.start();
        serverInstance = server;
        return server;
    }

    public static synchronized void stopServer() {
        if (serverInstance != null) {
            serverInstance.stop(0);
            serverInstance = null;
        }
        if (serverExecutor != null) {
            serverExecutor.shutdownNow();
            serverExecutor = null;
        }
    }

    private static void ensureInitialized() throws IOException, ClassNotFoundException {
        synchronized (DATA_LOCK) {
            File req = new File("./src/RoomRequestList");
            File booked = new File("./src/RoomBookedList");
            File courses = new File("./src/Monsoon2017_Course_info");
            File admins = new File("./src/AdminList");
            File facs = new File("./src/FacultyList");
            File stus = new File("./src/StudentList");
            if (!req.exists() || !booked.exists() || !courses.exists() || !admins.exists() || !facs.exists() || !stus.exists()) {
                new RoomBooking();
            }
        }
    }

    private static final class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            if (!"GET".equalsIgnoreCase(ex.getRequestMethod()) && !"HEAD".equalsIgnoreCase(ex.getRequestMethod())) {
                sendText(ex, 405, "text/plain; charset=utf-8", "Method Not Allowed");
                return;
            }
            String path = ex.getRequestURI().getPath();
            String fileName;
            String contentType;
            if (path == null || path.equals("/") || path.equals("/index.html")) {
                fileName = "index.html";
                contentType = "text/html; charset=utf-8";
            } else if (path.equals("/styles.css")) {
                fileName = "styles.css";
                contentType = "text/css; charset=utf-8";
            } else if (path.equals("/app.js")) {
                fileName = "app.js";
                contentType = "application/javascript; charset=utf-8";
            } else {
                fileName = "index.html";
                contentType = "text/html; charset=utf-8";
            }
            File target = new File("./src/web/" + fileName);
            if (!target.exists() || !target.isFile()) {
                sendText(ex, 404, "text/plain; charset=utf-8", "Not Found");
                return;
            }
            byte[] bytes = Files.readAllBytes(target.toPath());
            Headers h = ex.getResponseHeaders();
            h.set("Content-Type", contentType);
            h.set("Cache-Control", "no-cache");
            if ("HEAD".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(200, -1);
                ex.close();
                return;
            }
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private static final class ImageHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
                sendText(ex, 405, "text/plain; charset=utf-8", "Method Not Allowed");
                return;
            }
            String path = ex.getRequestURI().getPath();
            String rel = path.startsWith("/images/") ? path.substring("/images/".length()) : "";
            if (!rel.matches("[A-Za-z0-9._-]+")) {
                sendText(ex, 404, "text/plain; charset=utf-8", "Not Found");
                return;
            }
            File f = new File("./Images/" + rel);
            if (!f.exists() || !f.isFile()) {
                sendText(ex, 404, "text/plain; charset=utf-8", "Not Found");
                return;
            }
            String lower = rel.toLowerCase();
            String mime = lower.endsWith(".png") ? "image/png" : "image/jpeg";
            byte[] bytes = Files.readAllBytes(f.toPath());
            ex.getResponseHeaders().set("Content-Type", mime);
            ex.getResponseHeaders().set("Cache-Control", "max-age=3600");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private static final class ApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            String method = ex.getRequestMethod().toUpperCase();
            String path = ex.getRequestURI().getPath();
            String query = ex.getRequestURI().getRawQuery();
            try {
                if ("OPTIONS".equals(method)) {
                    ex.sendResponseHeaders(204, -1);
                    ex.close();
                    return;
                }
                if ("GET".equals(method) && "/api/health".equals(path)) {
                    sendJson(ex, 200, Collections.<String, Object>singletonMap("ok", Boolean.TRUE));
                    return;
                }
                if ("GET".equals(method) && "/api/meta".equals(path)) {
                    sendJson(ex, 200, buildMeta());
                    return;
                }
                if ("GET".equals(method) && "/api/me".equals(path)) {
                    handleMe(ex);
                    return;
                }
                if ("POST".equals(method) && "/api/login".equals(path)) {
                    handleLogin(ex);
                    return;
                }
                if ("POST".equals(method) && "/api/signup".equals(path)) {
                    handleSignup(ex);
                    return;
                }
                if ("POST".equals(method) && "/api/logout".equals(path)) {
                    handleLogout(ex);
                    return;
                }
                if ("POST".equals(method) && "/api/rooms/availability".equals(path)) {
                    handleRoomCheckOrBook(ex, false);
                    return;
                }
                if ("POST".equals(method) && "/api/rooms/book".equals(path)) {
                    handleRoomCheckOrBook(ex, true);
                    return;
                }
                if ("GET".equals(method) && "/api/bookings".equals(path)) {
                    handleGetBookings(ex);
                    return;
                }
                if ("POST".equals(method) && "/api/bookings/cancel".equals(path)) {
                    handleCancelBookings(ex);
                    return;
                }
                if ("GET".equals(method) && "/api/requests".equals(path)) {
                    handleGetRequests(ex);
                    return;
                }
                if ("POST".equals(method) && "/api/requests/accept".equals(path)) {
                    handleAcceptRequests(ex);
                    return;
                }
                if ("POST".equals(method) && "/api/requests/cancel".equals(path)) {
                    handleCancelRequests(ex);
                    return;
                }
                if ("GET".equals(method) && "/api/bookings/today".equals(path)) {
                    handleGetUserBookingHistory(ex, true);
                    return;
                }
                if ("GET".equals(method) && "/api/bookings/history".equals(path)) {
                    handleGetUserBookingHistory(ex, false);
                    return;
                }
                if ("GET".equals(method) && "/api/faculty/courses".equals(path)) {
                    handleFacultyCourses(ex);
                    return;
                }
                if ("GET".equals(method) && "/api/student/courses".equals(path)) {
                    handleStudentCourses(ex);
                    return;
                }
                if ("GET".equals(method) && "/api/courses/search".equals(path)) {
                    handleCourseSearch(ex, query);
                    return;
                }
                if ("POST".equals(method) && "/api/student/register".equals(path)) {
                    handleStudentRegister(ex);
                    return;
                }
                if ("GET".equals(method) && "/api/events".equals(path)) {
                    handleEvents(ex);
                    return;
                }
                sendError(ex, 404, "Endpoint not found.");
            } catch (IllegalArgumentException badReq) {
                sendError(ex, 400, badReq.getMessage());
            } catch (Exception err) {
                err.printStackTrace();
                sendError(ex, 500, "Server error: " + err.getMessage());
            }
        }
    }

    private static Map<String, Object> buildMeta() {
        Map<String, Object> meta = new LinkedHashMap<String, Object>();
        meta.put("roles", Arrays.asList("HOD", "Faculty", "Student"));
        meta.put("programs", Arrays.asList("B.Tech", "M.Tech", "Ph.D", "MBA", "BBA", "BCA", "Diploma"));
        meta.put("branches", Arrays.asList("CSE", "CST", "IT", "CSE AI&ML", "Mechanical", "Civil", "ECE", "EEE"));
        Map<String, Object> roomsByCap = new LinkedHashMap<String, Object>();
        roomsByCap.put("all", ALL_ROOMS);
        roomsByCap.put("Seminar Room (SR 1)", SEMINAR_ROOMS);
        roomsByCap.put("Building 1 Smart Classrooms", BLDG1_SMART_ROOMS);
        roomsByCap.put("Building 2 Classrooms", BLDG2_ROOMS);
        roomsByCap.put("Labs (LB 1 - LB 14)", LAB_ROOMS);
        meta.put("roomsByCapacity", roomsByCap);
        meta.put("capacityFilters", Arrays.asList(
            "All Rooms",
            "Seminar Room (SR 1)",
            "Building 1 Smart Classrooms",
            "Building 2 Classrooms",
            "Labs (LB 1 - LB 14)"
        ));
        return meta;
    }

    private static void handleMe(HttpExchange ex) throws Exception {
        SessionUser su = getSessionUser(ex);
        if (su == null) {
            sendError(ex, 401, "Not signed in.");
            return;
        }
        synchronized (DATA_LOCK) {
            User found = findUserByRoleAndCredentials(su);
            if (found == null) {
                sendError(ex, 401, "Session expired.");
                return;
            }
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("user", serializeProfile(found));
            sendJson(ex, 200, res);
        }
    }

    private static void handleLogin(HttpExchange ex) throws Exception {
        Map<String, Object> body = readJsonBody(ex);
        String email = str(body.get("email")).trim();
        String password = strRaw(body.get("password"));
        if (email.isEmpty()) {
            sendError(ex, 400, "Please enter your email address.");
            return;
        }
        if (!mainPage.isValidEmail(email)) {
            sendError(ex, 400, "Please enter a valid email address.");
            return;
        }
        if (password.isEmpty()) {
            sendError(ex, 400, "Please enter your password.");
            return;
        }

        synchronized (DATA_LOCK) {
            ensureInitialized();
            User user = Login.A_deserialize(email, password);
            String role = "HOD";
            if (user == null) {
                user = Login.F_deserialize(email, password);
                role = "Faculty";
            }
            if (user == null) {
                user = Login.S_deserialize(email, password);
                role = "Student";
            }
            if (user == null) {
                sendError(ex, 401, "Invalid email ID or password.");
                return;
            }
            String token = UUID.randomUUID().toString();
            SESSIONS.put(token, new SessionUser(role, email, password));
            setSessionCookie(ex, token);

            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("token", token);
            res.put("user", serializeProfile(user));
            sendJson(ex, 200, res);
        }
    }

    private static void handleSignup(HttpExchange ex) throws Exception {
        Map<String, Object> body = readJsonBody(ex);
        String name = str(body.get("name")).trim();
        String email = str(body.get("email")).trim();
        String password = strRaw(body.get("password"));
        String confirm = strRaw(body.get("confirmPassword"));
        String userType = str(body.get("userType")).trim();
        String program = str(body.get("program")).trim();
        String branch = str(body.get("branch")).trim();
        String rollNo = str(body.get("rollNo")).trim();
        String idNo = str(body.get("idNo")).trim();

        if (name.isEmpty()) {
            sendError(ex, 400, "Please enter your full name.");
            return;
        }
        if (email.isEmpty() || !mainPage.isValidEmail(email)) {
            sendError(ex, 400, "Please enter a valid email address.");
            return;
        }
        if (password.isEmpty()) {
            sendError(ex, 400, "Please enter a password.");
            return;
        }
        if (!password.equals(confirm)) {
            sendError(ex, 400, "Passwords do not match.");
            return;
        }
        if ("Admin".equalsIgnoreCase(userType)) {
            userType = "HOD";
        }
        if (!"HOD".equals(userType) && !"Faculty".equals(userType) && !"Student".equals(userType)) {
            sendError(ex, 400, "Please select an account type.");
            return;
        }
        if ("Student".equals(userType)) {
            if (rollNo.isEmpty() || !rollNo.matches("\\d+")) {
                sendError(ex, 400, "Please enter a valid numeric roll number.");
                return;
            }
            if (program.isEmpty()) {
                sendError(ex, 400, "Please select your course / program.");
                return;
            }
            if (branch.isEmpty()) {
                sendError(ex, 400, "Please select your branch.");
                return;
            }
        } else {
            if (idNo.isEmpty()) {
                sendError(ex, 400, "Please enter your ID number.");
                return;
            }
        }

        synchronized (DATA_LOCK) {
            ensureInitialized();
            List<Admin> admins = Login.get_AdminList();
            List<Faculty> faculties = Login.get_FacultyList();
            List<Student> students = Login.get_StudentList();
            if (emailExists(email, admins, faculties, students)) {
                sendError(ex, 409, "An account with this email ID already exists.");
                return;
            }

            User created;
            if ("HOD".equals(userType)) {
                Admin ad = new Admin();
                ad.set_Profile(name, email, password, "HOD", idNo);
                admins.add(ad);
                Signup.serialize_Adminlist(admins);
                created = ad;
            } else if ("Faculty".equals(userType)) {
                Faculty fac = new Faculty();
                fac.set_Profile(name, email, password, userType, idNo);
                faculties.add(fac);
                Signup.serialize_Facultylist(faculties);
                created = fac;
            } else {
                Student stu = new Student();
                stu.set_Profile(name, email, password, userType, program, branch, rollNo);
                students.add(stu);
                Signup.serialize_Studentlist(students);
                created = stu;
            }

            String token = UUID.randomUUID().toString();
            SESSIONS.put(token, new SessionUser(userType, email, password));
            setSessionCookie(ex, token);

            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("token", token);
            res.put("user", serializeProfile(created));
            sendJson(ex, 200, res);
        }
    }

    private static void handleLogout(HttpExchange ex) throws IOException {
        String token = extractToken(ex);
        if (token != null) {
            SESSIONS.remove(token);
        }
        ex.getResponseHeaders().add("Set-Cookie", "CBS_SESSION=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
        sendJson(ex, 200, Collections.<String, Object>singletonMap("ok", Boolean.TRUE));
    }

    private static void handleRoomCheckOrBook(HttpExchange ex, boolean allowBooking) throws Exception {
        SessionUser su = requireSession(ex);
        Map<String, Object> body = readJsonBody(ex);
        String rawDate = str(body.get("date")).trim();
        String roomName = str(body.get("room")).trim();
        String startRaw = str(body.get("startTime")).trim();
        String startAmPm = str(body.get("startAmPm")).trim();
        String endRaw = str(body.get("endTime")).trim();
        String endAmPm = str(body.get("endAmPm")).trim();
        String purpose = str(body.get("purpose")).trim();
        String audience = str(body.get("audience")).trim();

        LocalDate date = parseFlexibleDate(rawDate);
        if (date == null || date.isBefore(LocalDate.now())) {
            sendError(ex, 400, date == null ? "Please select a valid date." : "Please select today or a future date.");
            return;
        }
        if (roomName.isEmpty() || !ALL_ROOMS.contains(roomName)) {
            sendError(ex, 400, "Please select a valid room.");
            return;
        }
        int startMins = User.parseTime12ToMinutes(startRaw, startAmPm);
        if (startMins < 0) {
            sendError(ex, 400, "Please enter a valid 12-hour start time in hh:mm format (e.g., 09:30 AM).");
            return;
        }
        if (date.equals(LocalDate.now())) {
            LocalTime now = LocalTime.now();
            int nowMins = now.getHour() * 60 + now.getMinute();
            if (startMins <= nowMins) {
                sendError(ex, 400, "Start time for today must be in the future.");
                return;
            }
        }
        int endMins = User.parseTime12ToMinutes(endRaw, endAmPm);
        if (endMins < 0) {
            sendError(ex, 400, "Please enter a valid 12-hour end time in hh:mm format (e.g., 03:30 PM).");
            return;
        }
        if (endMins <= startMins) {
            sendError(ex, 400, "End time must be after start time.");
            return;
        }
        if (startMins < 540 || endMins > 1050) {
            sendError(ex, 400, "Bookings are allowed only between 09:00 and 17:30 (9:00 AM - 5:30 PM).");
            return;
        }

        String sDate = date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
        String timeSlot = User.formatTime24(startMins) + "-" + User.formatTime24(endMins);
        String displayRange = User.formatTime12(startMins) + " - " + User.formatTime12(endMins);
        int weekDay = User.toWeekDay(date);

        synchronized (DATA_LOCK) {
            ensureInitialized();
            User actor = findUserByRoleAndCredentials(su);
            if (actor == null) {
                sendError(ex, 401, "Session expired.");
                return;
            }
            List<Room> booked = RoomBooking.deserialize_RoomBookedList();
            boolean conflict = User.isSlotConflict(booked, roomName, weekDay, sDate, startMins, endMins);

            if (!allowBooking) {
                Map<String, Object> res = new LinkedHashMap<String, Object>();
                res.put("ok", Boolean.TRUE);
                res.put("available", Boolean.valueOf(!conflict));
                res.put("message", conflict
                    ? "Room " + roomName + " is already booked during " + displayRange + " on " + sDate + "."
                    : "Room " + roomName + " is available for " + displayRange + " on " + sDate + ".");
                sendJson(ex, 200, res);
                return;
            }

            if (conflict) {
                sendError(ex, 409, "This slot is already booked. Please pick another time or room.");
                return;
            }
            String advErr = User.validateAdvanceBooking(date, roomName, su.role);
            if (advErr != null) {
                sendError(ex, 400, advErr);
                return;
            }
            if (purpose.isEmpty() || audience.isEmpty()) {
                sendError(ex, 400, "Please enter both Purpose and Target Audience.");
                return;
            }

            Room room = new Room();
            room.setcourse(purpose);
            room.setday(weekDay);
            room.setdate(sDate);
            room.settime(timeSlot);
            room.setroom(roomName);
            room.setaudience(audience);
            room.setBookingId(UUID.randomUUID().toString());
            room.setOwnerEmail(su.email);

            if ("HOD".equals(su.role) || "Admin".equals(su.role) || "Faculty".equals(su.role)) {
                String actorName = actor instanceof Faculty ? ((Faculty) actor).getProfile().getname()
                        : ((Admin) actor).getProfile().getname();
                String normalizedRole = "Admin".equals(su.role) ? "HOD" : su.role;
                room.setuser("Faculty".equals(normalizedRole) ? "Faculty-" + actorName : "HOD");
                booked.add(room);
                RoomBooking.serialize_RoomBookedList(booked);
                User.recordBookingHistory(room, su.email, normalizedRole, "Accepted");
                Map<String, Object> res = new LinkedHashMap<String, Object>();
                res.put("ok", Boolean.TRUE);
                res.put("message", "Slot booked for " + roomName + " on " + sDate + " (" + displayRange + ").");
                sendJson(ex, 200, res);
            } else {
                Student stu = (Student) actor;
                room.setuser("Student-" + stu.getProfile().getname() + "(" + stu.getProfile().getrollno() + ")");
                List<Room> reqs = RoomBooking.deserialize_RoomReq();
                reqs.add(room);
                RoomBooking.serialize_RoomReq(reqs);
                User.recordBookingHistory(room, su.email, "Student", "Pending");
                Map<String, Object> res = new LinkedHashMap<String, Object>();
                res.put("ok", Boolean.TRUE);
                res.put("message", "Room request sent to HOD for " + roomName + " on " + sDate + ".");
                sendJson(ex, 200, res);
            }
        }
    }

    private static void handleGetBookings(HttpExchange ex) throws Exception {
        SessionUser su = requireRole(ex, "HOD", "Admin", "Faculty");
        if (su == null) return;
        synchronized (DATA_LOCK) {
            ensureInitialized();
            List<Room> booked = RoomBooking.deserialize_RoomBookedList();
            List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < booked.size(); i++) {
                Room r = booked.get(i);
                Map<String, Object> m = serializeRoomRow(i, r);
                boolean isTimetable = r.getdate() == null;
                m.put("bookedBy", isTimetable ? "As Per TimeTable" : safeStr(r.getUser()));
                m.put("canCancel", Boolean.valueOf(!isTimetable));
                items.add(m);
            }
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("bookings", items);
            sendJson(ex, 200, res);
        }
    }

    private static void handleCancelBookings(HttpExchange ex) throws Exception {
        SessionUser su = requireRole(ex, "HOD", "Admin", "Faculty");
        if (su == null) return;
        Map<String, Object> body = readJsonBody(ex);
        List<Integer> indices = toIntList(body.get("indices"));
        if (indices.isEmpty()) {
            sendError(ex, 400, "Select one or more non-timetable bookings to cancel.");
            return;
        }
        synchronized (DATA_LOCK) {
            ensureInitialized();
            List<Room> booked = RoomBooking.deserialize_RoomBookedList();
            Collections.sort(indices, Collections.reverseOrder());
            int removed = 0;
            for (Integer idxObj : indices) {
                int idx = idxObj.intValue();
                if (idx >= 0 && idx < booked.size()) {
                    Room r = booked.get(idx);
                    if (r.getdate() != null) {
                        booked.remove(idx);
                        User.updateBookingHistoryStatus(r, "Cancelled");
                        removed++;
                    }
                }
            }
            if (removed == 0) {
                sendError(ex, 400, "Select one or more non-timetable bookings to cancel.");
                return;
            }
            RoomBooking.serialize_RoomBookedList(booked);
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("removed", Integer.valueOf(removed));
            res.put("message", "Cancelled " + removed + " booking(s).");
            sendJson(ex, 200, res);
        }
    }

    private static void handleGetRequests(HttpExchange ex) throws Exception {
        SessionUser su = requireRole(ex, "HOD", "Admin");
        if (su == null) return;
        synchronized (DATA_LOCK) {
            ensureInitialized();
            List<Room> reqs = pruneExpiredRequests(RoomBooking.deserialize_RoomReq());
            List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < reqs.size(); i++) {
                Room r = reqs.get(i);
                Map<String, Object> m = serializeRoomRow(i, r);
                m.put("bookedBy", safeStr(r.getUser()));
                items.add(m);
            }
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("requests", items);
            sendJson(ex, 200, res);
        }
    }

    private static void handleAcceptRequests(HttpExchange ex) throws Exception {
        SessionUser su = requireRole(ex, "HOD", "Admin");
        if (su == null) return;
        Map<String, Object> body = readJsonBody(ex);
        List<Integer> indices = toIntList(body.get("indices"));
        if (indices.isEmpty()) {
            sendError(ex, 400, "Select one or more requests to approve.");
            return;
        }
        synchronized (DATA_LOCK) {
            ensureInitialized();
            List<Room> reqs = pruneExpiredRequests(RoomBooking.deserialize_RoomReq());
            List<Room> booked = RoomBooking.deserialize_RoomBookedList();
            Collections.sort(indices, Collections.reverseOrder());
            int accepted = 0;
            for (Integer idxObj : indices) {
                int idx = idxObj.intValue();
                if (idx >= 0 && idx < reqs.size()) {
                    Room src = reqs.get(idx);
                    Room room = new Room();
                    room.setcourse(src.getcourse());
                    room.setday(src.getDay());
                    room.setdate(src.getdate());
                    room.settime(src.gettime());
                    room.setroom(src.getRoom());
                    room.setaudience(src.getAudience());
                    room.setuser(src.getUser());
                    room.setBookingId(src.getBookingId());
                    room.setOwnerEmail(src.getOwnerEmail());
                    booked.add(room);
                    reqs.remove(idx);
                    User.updateBookingHistoryStatus(room, "Accepted");
                    accepted++;
                }
            }
            if (accepted == 0) {
                sendError(ex, 400, "No valid requests selected.");
                return;
            }
            RoomBooking.serialize_RoomReq(reqs);
            RoomBooking.serialize_RoomBookedList(booked);
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("accepted", Integer.valueOf(accepted));
            res.put("message", "Approved " + accepted + " room request(s).");
            sendJson(ex, 200, res);
        }
    }

    private static void handleCancelRequests(HttpExchange ex) throws Exception {
        SessionUser su = requireRole(ex, "HOD", "Admin");
        if (su == null) return;
        Map<String, Object> body = readJsonBody(ex);
        List<Integer> indices = toIntList(body.get("indices"));
        if (indices.isEmpty()) {
            sendError(ex, 400, "Select one or more requests to cancel.");
            return;
        }
        synchronized (DATA_LOCK) {
            ensureInitialized();
            List<Room> reqs = pruneExpiredRequests(RoomBooking.deserialize_RoomReq());
            Collections.sort(indices, Collections.reverseOrder());
            int cancelled = 0;
            for (Integer idxObj : indices) {
                int idx = idxObj.intValue();
                if (idx >= 0 && idx < reqs.size()) {
                    Room removedReq = reqs.remove(idx);
                    User.updateBookingHistoryStatus(removedReq, "Cancelled");
                    cancelled++;
                }
            }
            if (cancelled == 0) {
                sendError(ex, 400, "No valid requests selected.");
                return;
            }
            RoomBooking.serialize_RoomReq(reqs);
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("cancelled", Integer.valueOf(cancelled));
            res.put("message", "Cancelled " + cancelled + " student request(s).");
            sendJson(ex, 200, res);
        }
    }

    private static void handleGetUserBookingHistory(HttpExchange ex, boolean todayOnly) throws Exception {
        SessionUser su = requireSession(ex);
        synchronized (DATA_LOCK) {
            ensureInitialized();
            User actor = findUserByRoleAndCredentials(su);
            if (actor == null) {
                sendError(ex, 401, "Session expired.");
                return;
            }
            Profile p = actor instanceof Admin ? ((Admin) actor).getProfile()
                    : (actor instanceof Faculty ? ((Faculty) actor).getProfile() : ((Student) actor).getProfile());
            List<BookingRecord> records = todayOnly
                    ? User.getBookingsForUserToday(p)
                    : User.getBookingsHistoryPastMonth(p);
            List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
            for (BookingRecord rec : records) {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("id", safeStr(rec.id));
                m.put("room", safeStr(rec.room));
                m.put("purpose", safeStr(rec.purpose));
                m.put("schedule", (!safeStr(rec.slotDate).isEmpty() ? rec.slotDate + " · " : "") + safeStr(rec.timeSlot));
                m.put("slotDate", safeStr(rec.slotDate));
                m.put("timeSlot", safeStr(rec.timeSlot));
                m.put("status", safeStr(rec.status));
                m.put("bookedOn", safeStr(rec.bookedOnDate));
                items.add(m);
            }
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("items", items);
            sendJson(ex, 200, res);
        }
    }

    private static List<Room> pruneExpiredRequests(List<Room> reqs) throws IOException {
        if (reqs == null) {
            return new ArrayList<Room>();
        }
        boolean changed = false;
        SimpleDateFormat myFormat = new SimpleDateFormat("dd-MM-yyyy");
        Date now = new Date();
        for (int i = reqs.size() - 1; i >= 0; i--) {
            Room r = reqs.get(i);
            if (r.getdate() != null) {
                try {
                    Date d1 = myFormat.parse(r.getdate());
                    long diff = (now.getTime() - d1.getTime()) / (1000L * 60L * 60L * 24L);
                    if (diff >= 5) {
                        reqs.remove(i);
                        changed = true;
                    }
                } catch (ParseException ignored) {
                }
            }
        }
        if (changed) {
            RoomBooking.serialize_RoomReq(reqs);
        }
        return reqs;
    }

    private static void handleFacultyCourses(HttpExchange ex) throws Exception {
        SessionUser su = requireRole(ex, "Faculty");
        if (su == null) return;
        synchronized (DATA_LOCK) {
            ensureInitialized();
            Faculty fac = (Faculty) findUserByRoleAndCredentials(su);
            if (fac == null) {
                sendError(ex, 401, "Session expired.");
                return;
            }
            List<Course> all = CourseDatabase.deserialize();
            List<Map<String, Object>> mine = new ArrayList<Map<String, Object>>();
            String facName = fac.getProfile().getname().toLowerCase();
            for (Course c : all) {
                if (c.getInstructor() != null && c.getInstructor().toLowerCase().contains(facName)) {
                    mine.add(serializeCourse(c));
                }
            }
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("courses", mine);
            sendJson(ex, 200, res);
        }
    }

    private static void handleStudentCourses(HttpExchange ex) throws Exception {
        SessionUser su = requireRole(ex, "Student");
        if (su == null) return;
        synchronized (DATA_LOCK) {
            ensureInitialized();
            Student stu = (Student) findUserByRoleAndCredentials(su);
            if (stu == null) {
                sendError(ex, 401, "Session expired.");
                return;
            }
            List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
            if (stu.mycourses != null) {
                for (Course c : stu.mycourses) {
                    out.add(serializeCourse(c));
                }
            }
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("courses", out);
            sendJson(ex, 200, res);
        }
    }

    private static void handleCourseSearch(HttpExchange ex, String rawQuery) throws Exception {
        SessionUser su = requireRole(ex, "Student");
        if (su == null) return;
        String kw = parseQueryParam(rawQuery, "q").trim().toLowerCase();
        synchronized (DATA_LOCK) {
            ensureInitialized();
            Student stu = (Student) findUserByRoleAndCredentials(su);
            if (stu == null) {
                sendError(ex, 401, "Session expired.");
                return;
            }
            List<Course> all = CourseDatabase.deserialize();
            List<Course> enrolled = stu.mycourses != null ? stu.mycourses : new ArrayList<Course>();
            List<Map<String, Object>> matches = new ArrayList<Map<String, Object>>();

            for (Course c : all) {
                boolean hit = kw.isEmpty();
                if (!hit && c.getPc() != null) {
                    for (String pc : c.getPc()) {
                        if (pc != null && pc.replace(".", "").toLowerCase().contains(kw)) {
                            hit = true;
                            break;
                        }
                    }
                }
                if (!hit && c.getcourse() != null && c.getcourse().toLowerCase().contains(kw)) {
                    hit = true;
                }
                if (hit) {
                    Map<String, Object> m = serializeCourse(c);
                    boolean registered = false;
                    boolean conflict = false;
                    for (Course exC : enrolled) {
                        if (c.getcourse().trim().equalsIgnoreCase(exC.getcourse().trim())) {
                            registered = true;
                            break;
                        }
                        if (Student.coursesConflict(c, exC)) {
                            conflict = true;
                        }
                    }
                    boolean elective = c.gettype() != null && c.gettype().contains("Elective");
                    m.put("elective", Boolean.valueOf(elective));
                    m.put("registered", Boolean.valueOf(registered));
                    m.put("conflict", Boolean.valueOf(conflict));
                    matches.add(m);
                }
            }
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("courses", matches);
            sendJson(ex, 200, res);
        }
    }

    private static void handleStudentRegister(HttpExchange ex) throws Exception {
        SessionUser su = requireRole(ex, "Student");
        if (su == null) return;
        Map<String, Object> body = readJsonBody(ex);
        List<String> names = toStringList(body.get("courseNames"));
        if (names.isEmpty()) {
            sendError(ex, 400, "Select an elective course to register.");
            return;
        }
        synchronized (DATA_LOCK) {
            ensureInitialized();
            List<Student> students = Login.get_StudentList();
            Student stu = null;
            int stuIdx = -1;
            for (int i = 0; i < students.size(); i++) {
                Student s = students.get(i);
                if (s.getProfile().getemail().equalsIgnoreCase(su.email) && s.getProfile().getpassword().equals(su.password)) {
                    stu = s;
                    stuIdx = i;
                    break;
                }
            }
            if (stu == null) {
                sendError(ex, 401, "Session expired.");
                return;
            }
            if (stu.mycourses == null) {
                stu.mycourses = new ArrayList<Course>();
            }
            List<Course> catalog = CourseDatabase.deserialize();
            List<Course> selected = new ArrayList<Course>();
            for (String targetName : names) {
                for (Course c : catalog) {
                    if (c.gettype() != null && c.gettype().contains("Elective") && c.getcourse().trim().equalsIgnoreCase(targetName.trim())) {
                        selected.add(c);
                        break;
                    }
                }
            }
            if (selected.isEmpty()) {
                sendError(ex, 400, "Select an elective course to register.");
                return;
            }

            boolean anyReg = false, anyDup = false, anyConf = false;
            for (Course cand : selected) {
                boolean dup = false;
                boolean conf = false;
                for (Course existing : stu.mycourses) {
                    if (cand.getcourse().trim().equalsIgnoreCase(existing.getcourse().trim())) {
                        dup = true;
                        break;
                    }
                    if (Student.coursesConflict(cand, existing)) {
                        conf = true;
                        break;
                    }
                }
                if (!dup && !conf) {
                    for (Course other : selected) {
                        if (other != cand && Student.coursesConflict(cand, other)) {
                            conf = true;
                            break;
                        }
                    }
                }
                if (dup) anyDup = true;
                else if (conf) anyConf = true;
                else {
                    stu.mycourses.add(cand);
                    stu.my_courses = stu.mycourses;
                    anyReg = true;
                }
            }

            if (anyReg) {
                students.set(stuIdx, stu);
                Student.serialize_Studentlist(students);
                Map<String, Object> res = new LinkedHashMap<String, Object>();
                res.put("ok", Boolean.TRUE);
                res.put("message", "Course registration updated successfully.");
                sendJson(ex, 200, res);
            } else if (anyConf) {
                sendError(ex, 409, "Timings in conflict with your current timetable.");
            } else if (anyDup) {
                sendError(ex, 409, "Selected course is already registered.");
            } else {
                sendError(ex, 400, "No courses were registered.");
            }
        }
    }

    private static void handleEvents(HttpExchange ex) throws Exception {
        requireSession(ex);
        synchronized (DATA_LOCK) {
            ensureInitialized();
            List<Room> booked = RoomBooking.deserialize_RoomBookedList();
            List<Map<String, Object>> events = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < booked.size(); i++) {
                Room r = booked.get(i);
                if (r.getdate() != null) {
                    Map<String, Object> m = serializeRoomRow(i, r);
                    m.put("bookedBy", safeStr(r.getUser()));
                    events.add(m);
                }
            }
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("ok", Boolean.TRUE);
            res.put("events", events);
            sendJson(ex, 200, res);
        }
    }

    private static Map<String, Object> serializeProfile(User u) {
        Profile p;
        if (u instanceof Admin) p = ((Admin) u).getProfile();
        else if (u instanceof Faculty) p = ((Faculty) u).getProfile();
        else p = ((Student) u).getProfile();
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("name", safeStr(p.getname()));
        m.put("email", safeStr(p.getemail()));
        String roleDisplay = "Admin".equalsIgnoreCase(p.getusertype()) ? "HOD" : safeStr(p.getusertype());
        m.put("userType", roleDisplay);
        m.put("program", safeStr(p.getprogram()));
        m.put("branch", safeStr(p.getbranch()));
        m.put("rollNo", safeStr(p.getrollno()));
        m.put("idNo", safeStr(p.getidno()));
        m.put("password", safeStr(p.getpassword()));
        return m;
    }

    private static Map<String, Object> serializeRoomRow(int idx, Room r) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("index", Integer.valueOf(idx));
        m.put("room", safeStr(r.getRoom()));
        m.put("purpose", safeStr(r.getcourse()));
        m.put("day", Integer.valueOf(r.getDay()));
        m.put("dayLabel", User.formatDayLabel(r.getDay()));
        m.put("date", r.getdate());
        m.put("time", safeStr(r.gettime()));
        m.put("audience", safeStr(r.getAudience()));
        String sched = r.getdate() != null
            ? User.formatDayLabel(r.getDay()) + " · " + r.getdate() + " · " + safeStr(r.gettime())
            : User.formatDayLabel(r.getDay()) + " · " + safeStr(r.gettime());
        m.put("schedule", sched);
        return m;
    }

    private static Map<String, Object> serializeCourse(Course c) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("code", safeStr(c.getcode()));
        m.put("name", safeStr(c.getcourse()));
        m.put("type", safeStr(c.gettype()));
        m.put("instructor", safeStr(c.getInstructor()));
        List<Map<String, Object>> slots = new ArrayList<Map<String, Object>>();
        if (c.getRoomList() != null) {
            for (Room r : c.getRoomList()) {
                Map<String, Object> s = new LinkedHashMap<String, Object>();
                s.put("dayLabel", User.formatDayLabel(r.getDay()));
                s.put("time", safeStr(r.gettime()));
                s.put("room", safeStr(r.getRoom()));
                slots.add(s);
            }
        }
        m.put("slots", slots);
        List<String> pcs = new ArrayList<String>();
        if (c.getPc() != null) {
            for (String p : c.getPc()) {
                if (p != null && !p.trim().isEmpty()) {
                    pcs.add(p.trim());
                }
            }
        }
        m.put("postConditions", pcs);
        return m;
    }

    private static User findUserByRoleAndCredentials(SessionUser su) throws IOException, ClassNotFoundException {
        if ("HOD".equals(su.role) || "Admin".equals(su.role)) return Login.A_deserialize(su.email, su.password);
        if ("Faculty".equals(su.role)) return Login.F_deserialize(su.email, su.password);
        return Login.S_deserialize(su.email, su.password);
    }

    private static boolean emailExists(String email, List<Admin> admins, List<Faculty> facs, List<Student> stus) {
        for (Admin a : admins) if (a.getProfile().getemail().equalsIgnoreCase(email)) return true;
        for (Faculty f : facs) if (f.getProfile().getemail().equalsIgnoreCase(email)) return true;
        for (Student s : stus) if (s.getProfile().getemail().equalsIgnoreCase(email)) return true;
        return false;
    }

    private static LocalDate parseFlexibleDate(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        for (String fmt : new String[]{"yyyy-MM-dd", "dd-MM-yyyy"}) {
            try {
                return LocalDate.parse(raw, DateTimeFormatter.ofPattern(fmt));
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static SessionUser getSessionUser(HttpExchange ex) {
        String token = extractToken(ex);
        return token != null ? SESSIONS.get(token) : null;
    }

    private static SessionUser requireSession(HttpExchange ex) throws IOException {
        SessionUser su = getSessionUser(ex);
        if (su == null) {
            throw new IllegalArgumentException("Please sign in first.");
        }
        return su;
    }

    private static SessionUser requireRole(HttpExchange ex, String... allowedRoles) throws IOException {
        SessionUser su = getSessionUser(ex);
        if (su == null) {
            sendError(ex, 401, "Please sign in first.");
            return null;
        }
        for (String role : allowedRoles) {
            if (role.equals(su.role)) {
                return su;
            }
        }
        sendError(ex, 403, "You do not have permission for this action.");
        return null;
    }

    private static String extractToken(HttpExchange ex) {
        String headerToken = ex.getRequestHeaders().getFirst("X-Session-Token");
        if (headerToken != null && !headerToken.trim().isEmpty()) {
            return headerToken.trim();
        }
        List<String> cookies = ex.getRequestHeaders().get("Cookie");
        if (cookies != null) {
            for (String c : cookies) {
                for (String part : c.split(";")) {
                    String[] kv = part.trim().split("=", 2);
                    if (kv.length == 2 && "CBS_SESSION".equals(kv[0].trim())) {
                        return kv[1].trim();
                    }
                }
            }
        }
        return null;
    }

    private static void setSessionCookie(HttpExchange ex, String token) {
        ex.getResponseHeaders().add("Set-Cookie", "CBS_SESSION=" + token + "; Path=/; HttpOnly; SameSite=Lax");
    }

    private static String parseQueryParam(String rawQuery, String name) {
        if (rawQuery == null || rawQuery.isEmpty()) return "";
        for (String pair : rawQuery.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length >= 1 && name.equals(kv[0])) {
                try {
                    return kv.length > 1 ? URLDecoder.decode(kv[1], "UTF-8") : "";
                } catch (Exception e) {
                    return kv.length > 1 ? kv[1] : "";
                }
            }
        }
        return "";
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> readJsonBody(HttpExchange ex) throws IOException {
        String raw = readBody(ex.getRequestBody());
        if (raw.trim().isEmpty()) {
            return new LinkedHashMap<String, Object>();
        }
        Object parsed = new JsonParser(raw).parseValue();
        if (parsed instanceof Map) {
            return (Map<String, Object>) parsed;
        }
        throw new IllegalArgumentException("Expected JSON object.");
    }

    private static String readBody(InputStream is) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static List<Integer> toIntList(Object obj) {
        List<Integer> list = new ArrayList<Integer>();
        if (obj instanceof List) {
            for (Object item : (List<?>) obj) {
                if (item instanceof Number) {
                    list.add(Integer.valueOf(((Number) item).intValue()));
                } else if (item != null) {
                    try {
                        list.add(Integer.valueOf(Integer.parseInt(item.toString().trim())));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return list;
    }

    private static List<String> toStringList(Object obj) {
        List<String> list = new ArrayList<String>();
        if (obj instanceof List) {
            for (Object item : (List<?>) obj) {
                if (item != null && !item.toString().trim().isEmpty()) {
                    list.add(item.toString());
                }
            }
        }
        return list;
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private static String strRaw(Object o) {
        return o == null ? "" : o.toString();
    }

    private static String safeStr(String s) {
        return s == null ? "" : s;
    }

    private static void sendError(HttpExchange ex, int status, String message) throws IOException {
        Map<String, Object> err = new LinkedHashMap<String, Object>();
        err.put("ok", Boolean.FALSE);
        err.put("error", message);
        sendJson(ex, status, err);
    }

    private static void sendJson(HttpExchange ex, int status, Object obj) throws IOException {
        byte[] bytes = toJson(obj).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendText(HttpExchange ex, int status, String mime, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", mime);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    @SuppressWarnings("unchecked")
    private static String toJson(Object val) {
        if (val == null) return "null";
        if (val instanceof Boolean || val instanceof Number) return val.toString();
        if (val instanceof Map) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<Object, Object> e : ((Map<Object, Object>) val).entrySet()) {
                if (!first) sb.append(',');
                first = false;
                sb.append(quoteJson(e.getKey().toString())).append(':').append(toJson(e.getValue()));
            }
            return sb.append('}').toString();
        }
        if (val instanceof List) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : (List<?>) val) {
                if (!first) sb.append(',');
                first = false;
                sb.append(toJson(item));
            }
            return sb.append(']').toString();
        }
        return quoteJson(val.toString());
    }

    private static String quoteJson(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }

    private static final class JsonParser {
        private final String s;
        private int pos = 0;

        JsonParser(String s) {
            this.s = s;
        }

        Object parseValue() {
            skipWs();
            if (pos >= s.length()) throw new IllegalArgumentException("Unexpected end of JSON");
            char c = s.charAt(pos);
            if (c == '{') return parseObject();
            if (c == '[') return parseArray();
            if (c == '"') return parseString();
            if (c == 't' && s.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
            if (c == 'f' && s.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
            if (c == 'n' && s.startsWith("null", pos)) { pos += 4; return null; }
            if (c == '-' || Character.isDigit(c)) return parseNumber();
            throw new IllegalArgumentException("Invalid JSON token at " + pos);
        }

        private Map<String, Object> parseObject() {
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            pos++;
            skipWs();
            if (pos < s.length() && s.charAt(pos) == '}') {
                pos++;
                return map;
            }
            while (true) {
                skipWs();
                String key = parseString();
                skipWs();
                if (pos >= s.length() || s.charAt(pos) != ':') throw new IllegalArgumentException("Expected ':'");
                pos++;
                map.put(key, parseValue());
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ',') {
                    pos++;
                } else if (pos < s.length() && s.charAt(pos) == '}') {
                    pos++;
                    return map;
                } else {
                    throw new IllegalArgumentException("Expected ',' or '}'");
                }
            }
        }

        private List<Object> parseArray() {
            List<Object> arr = new ArrayList<Object>();
            pos++;
            skipWs();
            if (pos < s.length() && s.charAt(pos) == ']') {
                pos++;
                return arr;
            }
            while (true) {
                arr.add(parseValue());
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ',') {
                    pos++;
                } else if (pos < s.length() && s.charAt(pos) == ']') {
                    pos++;
                    return arr;
                } else {
                    throw new IllegalArgumentException("Expected ',' or ']'");
                }
            }
        }

        private String parseString() {
            if (pos >= s.length() || s.charAt(pos) != '"') throw new IllegalArgumentException("Expected '\"'");
            pos++;
            StringBuilder sb = new StringBuilder();
            while (pos < s.length()) {
                char c = s.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c == '\\') {
                    if (pos >= s.length()) throw new IllegalArgumentException("Unterminated escape");
                    char esc = s.charAt(pos++);
                    switch (esc) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            String hex = s.substring(pos, pos + 4);
                            pos += 4;
                            sb.append((char) Integer.parseInt(hex, 16));
                            break;
                        default: sb.append(esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated string");
        }

        private Number parseNumber() {
            int start = pos;
            if (s.charAt(pos) == '-') pos++;
            while (pos < s.length() && Character.isDigit(s.charAt(pos))) pos++;
            boolean isFloat = false;
            if (pos < s.length() && s.charAt(pos) == '.') {
                isFloat = true;
                pos++;
                while (pos < s.length() && Character.isDigit(s.charAt(pos))) pos++;
            }
            String num = s.substring(start, pos);
            return isFloat ? Double.valueOf(Double.parseDouble(num)) : Long.valueOf(Long.parseLong(num));
        }

        private void skipWs() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }
    }
}
