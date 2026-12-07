const crypto = require("node:crypto");
const {
  ALL_ROOMS,
  safeStr,
  isValidEmail,
  buildMeta,
  getNowInTz,
  parseFlexibleDate,
  formatDmy,
  toWeekDay,
  parseTime12ToMinutes,
  formatTime12,
  formatTime24,
  validateAdvanceBooking,
  isSlotConflict,
  coursesConflict,
  serializeProfile,
  serializeRoomRow,
  serializeCourse
} = require("./_lib/rules");
const {
  loadState,
  saveState,
  signSession,
  verifySession,
  emailExists,
  findUser,
  rehydrateSessionUserIfMissing,
  recordBookingHistory,
  updateBookingHistoryStatus,
  pruneExpiredRequests,
  getBookingsForUserToday,
  getBookingsHistoryPastMonth,
  getStudentRegisteredCourses
} = require("./_lib/store");

function sendJson(res, status, obj) {
  const payload = JSON.stringify(obj);
  res.statusCode = status;
  res.setHeader("Content-Type", "application/json; charset=utf-8");
  res.setHeader("Cache-Control", "no-store");
  res.end(payload);
}

function sendError(res, status, message) {
  sendJson(res, status, { ok: false, error: message });
}

function isHttpsRequest(req) {
  const proto = req.headers["x-forwarded-proto"];
  return typeof proto === "string" && proto.toLowerCase().includes("https");
}

function setSessionCookie(req, res, token) {
  const securePart = isHttpsRequest(req) ? "; Secure" : "";
  res.setHeader(
    "Set-Cookie",
    `CBS_SESSION=${token}; Path=/; HttpOnly; SameSite=Lax${securePart}`
  );
}

function clearSessionCookie(req, res) {
  const securePart = isHttpsRequest(req) ? "; Secure" : "";
  res.setHeader(
    "Set-Cookie",
    `CBS_SESSION=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax${securePart}`
  );
}

function extractToken(req) {
  const hdr = req.headers["x-session-token"];
  if (typeof hdr === "string" && hdr.trim()) {
    return hdr.trim();
  }
  const cookieHeader = req.headers.cookie;
  if (typeof cookieHeader === "string" && cookieHeader) {
    for (const part of cookieHeader.split(";")) {
      const eq = part.indexOf("=");
      if (eq > 0) {
        const k = part.slice(0, eq).trim();
        const v = part.slice(eq + 1).trim();
        if (k === "CBS_SESSION" && v) return v;
      }
    }
  }
  return null;
}

async function readJsonBody(req) {
  if (req.body && typeof req.body === "object" && !Buffer.isBuffer(req.body)) {
    return req.body;
  }
  if (typeof req.body === "string") {
    return req.body.trim() ? JSON.parse(req.body) : {};
  }
  if (Buffer.isBuffer(req.body)) {
    const str = req.body.toString("utf8").trim();
    return str ? JSON.parse(str) : {};
  }
  const chunks = [];
  for await (const chunk of req) {
    chunks.push(typeof chunk === "string" ? Buffer.from(chunk) : chunk);
  }
  const raw = Buffer.concat(chunks).toString("utf8").trim();
  if (!raw) return {};
  const parsed = JSON.parse(raw);
  if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
    throw new Error("Expected JSON object.");
  }
  return parsed;
}

function toIntList(val) {
  if (!Array.isArray(val)) return [];
  const out = [];
  for (const item of val) {
    if (typeof item === "number" && Number.isFinite(item)) {
      out.push(Math.trunc(item));
    } else if (item != null) {
      const n = Number.parseInt(String(item).trim(), 10);
      if (Number.isFinite(n)) out.push(n);
    }
  }
  return out;
}

function toStringList(val) {
  if (!Array.isArray(val)) return [];
  return val.filter(x => x != null && String(x).trim().length > 0).map(x => String(x));
}

function getSessionPayload(req) {
  const token = extractToken(req);
  return verifySession(token);
}

function requireRole(req, res, allowedRoles) {
  const session = getSessionPayload(req);
  if (!session) {
    sendError(res, 401, "Please sign in first.");
    return null;
  }
  if (!allowedRoles.includes(session.role)) {
    sendError(res, 403, "You do not have permission for this action.");
    return null;
  }
  return session;
}

function buildTokenForUser(role, user) {
  const profile = serializeProfile(user);
  return signSession({
    role,
    email: user.email,
    password: user.password,
    snapshot: {
      name: profile.name,
      program: profile.program,
      branch: profile.branch,
      rollNo: profile.rollNo,
      idNo: profile.idNo
    },
    exp: Date.now() + 7 * 24 * 60 * 60 * 1000
  });
}

async function handleMe(req, res) {
  const session = getSessionPayload(req);
  if (!session) {
    sendError(res, 401, "Not signed in.");
    return;
  }
  const state = await loadState();
  const found = rehydrateSessionUserIfMissing(state, session);
  if (!found) {
    sendError(res, 401, "Session expired.");
    return;
  }
  sendJson(res, 200, { ok: true, user: serializeProfile(found) });
}

async function handleLogin(req, res) {
  const body = await readJsonBody(req);
  const email = safeStr(body.email).trim();
  const password = safeStr(body.password);
  if (!email) {
    sendError(res, 400, "Please enter your email address.");
    return;
  }
  if (!isValidEmail(email)) {
    sendError(res, 400, "Please enter a valid email address.");
    return;
  }
  if (!password) {
    sendError(res, 400, "Please enter your password.");
    return;
  }

  const state = await loadState();
  let user = findUser(state, email, password, "HOD");
  let role = "HOD";
  if (!user) {
    user = findUser(state, email, password, "Faculty");
    role = "Faculty";
  }
  if (!user) {
    user = findUser(state, email, password, "Student");
    role = "Student";
  }
  if (!user) {
    sendError(res, 401, "Invalid email ID or password.");
    return;
  }

  const token = buildTokenForUser(role, user);
  setSessionCookie(req, res, token);
  sendJson(res, 200, { ok: true, token, user: serializeProfile(user) });
}

async function handleSignup(req, res) {
  const body = await readJsonBody(req);
  const name = safeStr(body.name).trim();
  const email = safeStr(body.email).trim();
  const password = safeStr(body.password);
  const confirm = safeStr(body.confirmPassword);
  let userType = safeStr(body.userType).trim();
  const program = safeStr(body.program).trim();
  const branch = safeStr(body.branch).trim();
  const rollNo = safeStr(body.rollNo).trim();
  const idNo = safeStr(body.idNo).trim();

  if (!name) {
    sendError(res, 400, "Please enter your full name.");
    return;
  }
  if (!email || !isValidEmail(email)) {
    sendError(res, 400, "Please enter a valid email address.");
    return;
  }
  if (!password) {
    sendError(res, 400, "Please enter a password.");
    return;
  }
  if (password !== confirm) {
    sendError(res, 400, "Passwords do not match.");
    return;
  }
  if (/^Admin$/i.test(userType)) {
    userType = "HOD";
  }
  if (userType !== "HOD" && userType !== "Faculty" && userType !== "Student") {
    sendError(res, 400, "Please select an account type.");
    return;
  }
  if (userType === "Student") {
    if (!rollNo || !/^\d+$/.test(rollNo)) {
      sendError(res, 400, "Please enter a valid numeric roll number.");
      return;
    }
    if (!program) {
      sendError(res, 400, "Please select your course / program.");
      return;
    }
    if (!branch) {
      sendError(res, 400, "Please select your branch.");
      return;
    }
  } else if (!idNo) {
    sendError(res, 400, "Please enter your ID number.");
    return;
  }

  const state = await loadState();
  if (emailExists(state, email)) {
    sendError(res, 409, "An account with this email ID already exists.");
    return;
  }

  let created;
  if (userType === "HOD") {
    created = { name, email, password, userType: "HOD", idNo, program: "", branch: "", rollNo: "" };
    state.admins.push(created);
  } else if (userType === "Faculty") {
    created = { name, email, password, userType: "Faculty", idNo, program: "", branch: "", rollNo: "" };
    state.faculties.push(created);
  } else {
    created = {
      name,
      email,
      password,
      userType: "Student",
      program,
      branch,
      rollNo,
      idNo: "",
      registeredCourseNames: state.courses.filter(c => c.type === "Mandatory").map(c => c.course)
    };
    state.students.push(created);
  }

  await saveState(state);
  const token = buildTokenForUser(userType, created);
  setSessionCookie(req, res, token);
  sendJson(res, 200, { ok: true, token, user: serializeProfile(created) });
}

function handleLogout(req, res) {
  clearSessionCookie(req, res);
  sendJson(res, 200, { ok: true });
}

async function handleRoomCheckOrBook(req, res, allowBooking) {
  const session = getSessionPayload(req);
  if (!session) {
    sendError(res, 400, "Please sign in first.");
    return;
  }
  const body = await readJsonBody(req);
  const rawDate = safeStr(body.date).trim();
  const roomName = safeStr(body.room).trim();
  const startRaw = safeStr(body.startTime).trim();
  const startAmPm = safeStr(body.startAmPm).trim();
  const endRaw = safeStr(body.endTime).trim();
  const endAmPm = safeStr(body.endAmPm).trim();
  const purpose = safeStr(body.purpose).trim();
  const audience = safeStr(body.audience).trim();

  const dateIso = parseFlexibleDate(rawDate);
  const nowTz = getNowInTz();
  if (!dateIso || dateIso < nowTz.iso) {
    sendError(res, 400, !dateIso ? "Please select a valid date." : "Please select today or a future date.");
    return;
  }
  if (!roomName || !ALL_ROOMS.includes(roomName)) {
    sendError(res, 400, "Please select a valid room.");
    return;
  }
  const startMins = parseTime12ToMinutes(startRaw, startAmPm);
  if (startMins < 0) {
    sendError(res, 400, "Please enter a valid 12-hour start time in hh:mm format (e.g., 09:30 AM).");
    return;
  }
  if (dateIso === nowTz.iso && startMins <= nowTz.minutes) {
    sendError(res, 400, "Start time for today must be in the future.");
    return;
  }
  const endMins = parseTime12ToMinutes(endRaw, endAmPm);
  if (endMins < 0) {
    sendError(res, 400, "Please enter a valid 12-hour end time in hh:mm format (e.g., 03:30 PM).");
    return;
  }
  if (endMins <= startMins) {
    sendError(res, 400, "End time must be after start time.");
    return;
  }
  if (startMins < 540 || endMins > 1050) {
    sendError(res, 400, "Bookings are allowed only between 09:00 and 17:30 (9:00 AM - 5:30 PM).");
    return;
  }

  const sDate = formatDmy(dateIso);
  const timeSlot = `${formatTime24(startMins)}-${formatTime24(endMins)}`;
  const displayRange = `${formatTime12(startMins)} - ${formatTime12(endMins)}`;
  const weekDay = toWeekDay(dateIso);

  const state = await loadState();
  const actor = rehydrateSessionUserIfMissing(state, session);
  if (!actor) {
    sendError(res, 401, "Session expired.");
    return;
  }
  const conflict = isSlotConflict(state.booked, roomName, weekDay, sDate, startMins, endMins);

  if (!allowBooking) {
    sendJson(res, 200, {
      ok: true,
      available: !conflict,
      message: conflict
        ? `Room ${roomName} is already booked during ${displayRange} on ${sDate}.`
        : `Room ${roomName} is available for ${displayRange} on ${sDate}.`
    });
    return;
  }

  if (conflict) {
    sendError(res, 409, "This slot is already booked. Please pick another time or room.");
    return;
  }
  const advErr = validateAdvanceBooking(dateIso, roomName, session.role);
  if (advErr) {
    sendError(res, 400, advErr);
    return;
  }
  if (!purpose || !audience) {
    sendError(res, 400, "Please enter both Purpose and Target Audience.");
    return;
  }

  const room = {
    course: purpose,
    day: weekDay,
    date: sDate,
    time: timeSlot,
    room: roomName,
    audience,
    bookingId: crypto.randomUUID(),
    ownerEmail: session.email,
    user: null
  };

  if (session.role === "HOD" || session.role === "Admin" || session.role === "Faculty") {
    const normalizedRole = session.role === "Admin" ? "HOD" : session.role;
    room.user = normalizedRole === "Faculty" ? `Faculty-${actor.name}` : "HOD";
    state.booked.push(room);
    recordBookingHistory(state, room, session.email, normalizedRole, "Accepted");
    await saveState(state);
    sendJson(res, 200, {
      ok: true,
      message: `Slot booked for ${roomName} on ${sDate} (${displayRange}).`
    });
  } else {
    room.user = `Student-${actor.name}(${actor.rollNo})`;
    state.requests.push(room);
    recordBookingHistory(state, room, session.email, "Student", "Pending");
    await saveState(state);
    sendJson(res, 200, {
      ok: true,
      message: `Room request sent to HOD for ${roomName} on ${sDate}.`
    });
  }
}

async function handleGetBookings(req, res) {
  if (!requireRole(req, res, ["HOD", "Admin", "Faculty"])) return;
  const state = await loadState();
  const items = state.booked.map((r, i) => {
    const m = serializeRoomRow(i, r);
    const isTimetable = r.date == null;
    m.bookedBy = isTimetable ? "As Per TimeTable" : safeStr(r.user);
    m.canCancel = !isTimetable;
    return m;
  });
  sendJson(res, 200, { ok: true, bookings: items });
}

async function handleCancelBookings(req, res) {
  if (!requireRole(req, res, ["HOD", "Admin", "Faculty"])) return;
  const body = await readJsonBody(req);
  const indices = toIntList(body.indices);
  if (indices.length === 0) {
    sendError(res, 400, "Select one or more non-timetable bookings to cancel.");
    return;
  }
  const state = await loadState();
  indices.sort((a, b) => b - a);
  let removed = 0;
  for (const idx of indices) {
    if (idx >= 0 && idx < state.booked.length) {
      const r = state.booked[idx];
      if (r.date != null) {
        state.booked.splice(idx, 1);
        updateBookingHistoryStatus(state, r, "Cancelled");
        removed++;
      }
    }
  }
  if (removed === 0) {
    sendError(res, 400, "Select one or more non-timetable bookings to cancel.");
    return;
  }
  await saveState(state);
  sendJson(res, 200, { ok: true, removed, message: `Cancelled ${removed} booking(s).` });
}

async function handleGetRequests(req, res) {
  if (!requireRole(req, res, ["HOD", "Admin"])) return;
  const state = await loadState();
  if (pruneExpiredRequests(state)) {
    await saveState(state);
  }
  const items = state.requests.map((r, i) => {
    const m = serializeRoomRow(i, r);
    m.bookedBy = safeStr(r.user);
    return m;
  });
  sendJson(res, 200, { ok: true, requests: items });
}

async function handleAcceptRequests(req, res) {
  if (!requireRole(req, res, ["HOD", "Admin"])) return;
  const body = await readJsonBody(req);
  const indices = toIntList(body.indices);
  if (indices.length === 0) {
    sendError(res, 400, "Select one or more requests to approve.");
    return;
  }
  const state = await loadState();
  pruneExpiredRequests(state);
  indices.sort((a, b) => b - a);
  let accepted = 0;
  for (const idx of indices) {
    if (idx >= 0 && idx < state.requests.length) {
      const src = state.requests[idx];
      const room = {
        course: src.course,
        day: src.day,
        date: src.date,
        time: src.time,
        room: src.room,
        audience: src.audience,
        user: src.user,
        bookingId: src.bookingId,
        ownerEmail: src.ownerEmail
      };
      state.booked.push(room);
      state.requests.splice(idx, 1);
      updateBookingHistoryStatus(state, room, "Accepted");
      accepted++;
    }
  }
  if (accepted === 0) {
    sendError(res, 400, "No valid requests selected.");
    return;
  }
  await saveState(state);
  sendJson(res, 200, { ok: true, accepted, message: `Approved ${accepted} room request(s).` });
}

async function handleCancelRequests(req, res) {
  if (!requireRole(req, res, ["HOD", "Admin"])) return;
  const body = await readJsonBody(req);
  const indices = toIntList(body.indices);
  if (indices.length === 0) {
    sendError(res, 400, "Select one or more requests to cancel.");
    return;
  }
  const state = await loadState();
  pruneExpiredRequests(state);
  indices.sort((a, b) => b - a);
  let cancelled = 0;
  for (const idx of indices) {
    if (idx >= 0 && idx < state.requests.length) {
      const [removedReq] = state.requests.splice(idx, 1);
      updateBookingHistoryStatus(state, removedReq, "Cancelled");
      cancelled++;
    }
  }
  if (cancelled === 0) {
    sendError(res, 400, "No valid requests selected.");
    return;
  }
  await saveState(state);
  sendJson(res, 200, { ok: true, cancelled, message: `Cancelled ${cancelled} student request(s).` });
}

async function handleGetUserBookingHistory(req, res, todayOnly) {
  const session = getSessionPayload(req);
  if (!session) {
    sendError(res, 400, "Please sign in first.");
    return;
  }
  const state = await loadState();
  const actor = rehydrateSessionUserIfMissing(state, session);
  if (!actor) {
    sendError(res, 401, "Session expired.");
    return;
  }
  const records = todayOnly
    ? getBookingsForUserToday(state, actor)
    : getBookingsHistoryPastMonth(state, actor);
  const items = records.map(rec => ({
    id: safeStr(rec.id),
    room: safeStr(rec.room),
    purpose: safeStr(rec.purpose),
    schedule: `${rec.slotDate ? rec.slotDate + " · " : ""}${safeStr(rec.timeSlot)}`,
    slotDate: safeStr(rec.slotDate),
    timeSlot: safeStr(rec.timeSlot),
    status: safeStr(rec.status),
    bookedOn: safeStr(rec.bookedOnDate)
  }));
  sendJson(res, 200, { ok: true, items });
}

async function handleFacultyCourses(req, res) {
  const session = requireRole(req, res, ["Faculty"]);
  if (!session) return;
  const state = await loadState();
  const fac = rehydrateSessionUserIfMissing(state, session);
  if (!fac) {
    sendError(res, 401, "Session expired.");
    return;
  }
  const facName = safeStr(fac.name).toLowerCase();
  const mine = state.courses
    .filter(c => c.instructor && c.instructor.toLowerCase().includes(facName))
    .map(serializeCourse);
  sendJson(res, 200, { ok: true, courses: mine });
}

async function handleStudentCourses(req, res) {
  const session = requireRole(req, res, ["Student"]);
  if (!session) return;
  const state = await loadState();
  const stu = rehydrateSessionUserIfMissing(state, session);
  if (!stu) {
    sendError(res, 401, "Session expired.");
    return;
  }
  const courses = getStudentRegisteredCourses(state, stu).map(serializeCourse);
  sendJson(res, 200, { ok: true, courses });
}

async function handleCourseSearch(req, res, urlObj) {
  const session = requireRole(req, res, ["Student"]);
  if (!session) return;
  const kw = safeStr(urlObj.searchParams.get("q")).trim().toLowerCase();
  const state = await loadState();
  const stu = rehydrateSessionUserIfMissing(state, session);
  if (!stu) {
    sendError(res, 401, "Session expired.");
    return;
  }
  const enrolled = getStudentRegisteredCourses(state, stu);
  const matches = [];

  for (const c of state.courses) {
    let hit = kw.length === 0;
    if (!hit && Array.isArray(c.pc)) {
      hit = c.pc.some(pc => safeStr(pc).replace(/\./g, "").toLowerCase().includes(kw));
    }
    if (!hit && safeStr(c.course).toLowerCase().includes(kw)) {
      hit = true;
    }
    if (!hit) continue;

    let registered = false;
    let conflict = false;
    for (const exC of enrolled) {
      if (c.course.trim().toLowerCase() === exC.course.trim().toLowerCase()) {
        registered = true;
        break;
      }
      if (coursesConflict(c, exC)) {
        conflict = true;
      }
    }
    const serialized = serializeCourse(c);
    serialized.elective = safeStr(c.type).includes("Elective");
    serialized.registered = registered;
    serialized.conflict = conflict;
    matches.push(serialized);
  }
  sendJson(res, 200, { ok: true, courses: matches });
}

async function handleStudentRegister(req, res) {
  const session = requireRole(req, res, ["Student"]);
  if (!session) return;
  const body = await readJsonBody(req);
  const names = toStringList(body.courseNames);
  if (names.length === 0) {
    sendError(res, 400, "Select an elective course to register.");
    return;
  }
  const state = await loadState();
  const stu = rehydrateSessionUserIfMissing(state, session);
  if (!stu) {
    sendError(res, 401, "Session expired.");
    return;
  }
  if (!Array.isArray(stu.registeredCourseNames)) {
    stu.registeredCourseNames = state.courses.filter(c => c.type === "Mandatory").map(c => c.course);
  }
  const selected = [];
  for (const targetName of names) {
    const found = state.courses.find(
      c => safeStr(c.type).includes("Elective") && c.course.trim().toLowerCase() === targetName.trim().toLowerCase()
    );
    if (found) selected.push(found);
  }
  if (selected.length === 0) {
    sendError(res, 400, "Select an elective course to register.");
    return;
  }

  let anyReg = false, anyDup = false, anyConf = false;
  let enrolled = getStudentRegisteredCourses(state, stu);
  for (const cand of selected) {
    let dup = false;
    let conf = false;
    for (const existing of enrolled) {
      if (cand.course.trim().toLowerCase() === existing.course.trim().toLowerCase()) {
        dup = true;
        break;
      }
      if (coursesConflict(cand, existing)) {
        conf = true;
        break;
      }
    }
    if (!dup && !conf) {
      for (const other of selected) {
        if (other !== cand && coursesConflict(cand, other)) {
          conf = true;
          break;
        }
      }
    }
    if (dup) anyDup = true;
    else if (conf) anyConf = true;
    else {
      stu.registeredCourseNames.push(cand.course);
      enrolled = getStudentRegisteredCourses(state, stu);
      anyReg = true;
    }
  }

  if (anyReg) {
    await saveState(state);
    sendJson(res, 200, { ok: true, message: "Course registration updated successfully." });
  } else if (anyConf) {
    sendError(res, 409, "Timings in conflict with your current timetable.");
  } else if (anyDup) {
    sendError(res, 409, "Selected course is already registered.");
  } else {
    sendError(res, 400, "No courses were registered.");
  }
}

async function handleEvents(req, res) {
  const session = getSessionPayload(req);
  if (!session) {
    sendError(res, 400, "Please sign in first.");
    return;
  }
  const state = await loadState();
  const events = [];
  state.booked.forEach((r, i) => {
    if (r.date != null) {
      const m = serializeRoomRow(i, r);
      m.bookedBy = safeStr(r.user);
      events.push(m);
    }
  });
  sendJson(res, 200, { ok: true, events });
}

module.exports = async function handler(req, res) {
  const method = (req.method || "GET").toUpperCase();
  const urlObj = new URL(req.url || "/", "http://localhost");
  const path = urlObj.pathname;

  try {
    if (method === "OPTIONS") {
      res.statusCode = 204;
      res.end();
      return;
    }
    if (method === "GET" && path === "/api/health") {
      sendJson(res, 200, { ok: true });
      return;
    }
    if (method === "GET" && path === "/api/meta") {
      sendJson(res, 200, buildMeta());
      return;
    }
    if (method === "GET" && path === "/api/me") {
      await handleMe(req, res);
      return;
    }
    if (method === "POST" && path === "/api/login") {
      await handleLogin(req, res);
      return;
    }
    if (method === "POST" && path === "/api/signup") {
      await handleSignup(req, res);
      return;
    }
    if (method === "POST" && path === "/api/logout") {
      handleLogout(req, res);
      return;
    }
    if (method === "POST" && path === "/api/rooms/availability") {
      await handleRoomCheckOrBook(req, res, false);
      return;
    }
    if (method === "POST" && path === "/api/rooms/book") {
      await handleRoomCheckOrBook(req, res, true);
      return;
    }
    if (method === "GET" && path === "/api/bookings") {
      await handleGetBookings(req, res);
      return;
    }
    if (method === "POST" && path === "/api/bookings/cancel") {
      await handleCancelBookings(req, res);
      return;
    }
    if (method === "GET" && path === "/api/requests") {
      await handleGetRequests(req, res);
      return;
    }
    if (method === "POST" && path === "/api/requests/accept") {
      await handleAcceptRequests(req, res);
      return;
    }
    if (method === "POST" && path === "/api/requests/cancel") {
      await handleCancelRequests(req, res);
      return;
    }
    if (method === "GET" && path === "/api/bookings/today") {
      await handleGetUserBookingHistory(req, res, true);
      return;
    }
    if (method === "GET" && path === "/api/bookings/history") {
      await handleGetUserBookingHistory(req, res, false);
      return;
    }
    if (method === "GET" && path === "/api/faculty/courses") {
      await handleFacultyCourses(req, res);
      return;
    }
    if (method === "GET" && path === "/api/student/courses") {
      await handleStudentCourses(req, res);
      return;
    }
    if (method === "GET" && path === "/api/courses/search") {
      await handleCourseSearch(req, res, urlObj);
      return;
    }
    if (method === "POST" && path === "/api/student/register") {
      await handleStudentRegister(req, res);
      return;
    }
    if (method === "GET" && path === "/api/events") {
      await handleEvents(req, res);
      return;
    }
    sendError(res, 404, "Endpoint not found.");
  } catch (err) {
    if (err instanceof SyntaxError || err.message === "Expected JSON object.") {
      sendError(res, 400, "Invalid JSON payload.");
      return;
    }
    console.error("API Error:", err);
    sendError(res, 500, "Server error: " + (err && err.message ? err.message : "Unknown error"));
  }
};
