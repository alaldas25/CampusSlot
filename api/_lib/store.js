const fs = require("node:fs");
const path = require("node:path");
const crypto = require("node:crypto");
const {
  safeStr,
  todayIso,
  addDaysIso,
  addMonthsIso,
  parseDmyToMs,
  formatTime24
} = require("./rules");

const KV_URL = process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL || "";
const KV_TOKEN = process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN || "";
const KV_STATE_KEY = process.env.CAMPUSSLOT_KV_KEY || "campusslot:state:v1";
const TMP_STATE_FILE = process.env.CAMPUSSLOT_TMP_FILE || "/tmp/campusslot-state.json";

const AUTH_SECRET =
  process.env.AUTH_SECRET ||
  process.env.SESSION_SECRET ||
  crypto.createHash("sha256")
    .update(process.env.VERCEL_PROJECT_ID || process.env.VERCEL_URL || "campusslot-local-dev-secret")
    .digest("hex");

function resolveDataFile(fileName) {
  const candidates = [
    path.join(__dirname, "..", "_data", fileName),
    path.join(process.cwd(), "api", "_data", fileName),
    path.join(process.cwd(), "src", fileName)
  ];
  for (const p of candidates) {
    if (fs.existsSync(p)) return p;
  }
  throw new Error(`Required data file missing: ${fileName}`);
}

function parseCsvTimePart(rawPart, isEndPart, startHour24) {
  let cleaned = safeStr(rawPart).replace(/:/g, "").trim().toUpperCase();
  const hasAm = cleaned.endsWith("AM");
  const hasPm = cleaned.endsWith("PM");
  if (hasAm || hasPm) {
    cleaned = cleaned.slice(0, -2).trim();
  }
  const val = Number(cleaned);
  let hour = Math.floor(val / 100);
  const min = val % 100;
  if (hasPm && hour < 12) {
    hour += 12;
  } else if (!hasAm && !hasPm) {
    if (hour < 8 || (isEndPart && hour < startHour24 && hour < 12)) {
      hour += 12;
    }
  }
  return formatTime24(hour * 60 + min);
}

function parseCsvTimeRange(rawRange) {
  const [startRaw, endRaw] = safeStr(rawRange).trim().split("-");
  const startStr = parseCsvTimePart(startRaw, false, 0);
  const startHour = Math.floor(Number(startStr) / 100);
  const endStr = parseCsvTimePart(endRaw, true, startHour);
  return `${startStr}-${endStr}`;
}

function getRoomCapacity(roomName) {
  const n = safeStr(roomName).trim().toUpperCase();
  if (n === "SR 1") return 120;
  if (n.startsWith("LH ")) return 60;
  if (n.startsWith("LB ")) return 30;
  return 60;
}

function parseInitialCatalogAndTimetable() {
  const apLines = fs.readFileSync(resolveDataFile("AP_Project.csv"), "utf8")
    .split(/\r?\n/)
    .filter(l => l.trim().length > 0);
  const pcLines = fs.readFileSync(resolveDataFile("Post_Conditions.csv"), "utf8")
    .split(/\r?\n/)
    .filter(l => l.trim().length > 0);

  const courseSlots = [];
  const booked = [];

  for (let idx = 1; idx < apLines.length; idx++) {
    const fields = apLines[idx].split(",");
    if (fields.length < 7) continue;
    const courseName = fields[1].trim();
    let dayCount = 0;
    let i = 6;
    for (; i < fields.length - 2; i++) {
      dayCount += 1;
      const cell = fields[i].trim();
      if (cell !== "-" && cell !== '-\"') {
        for (const rawEntry of cell.split(";")) {
          const entry = rawEntry.trim();
          if (!entry || entry === "-") continue;
          const tv = entry.split("$");
          const rawRoom = tv.length > 1 ? tv[1].replace(/\"/g, " ").trim() : "";
          const unassigned = !rawRoom || /^unassigned$/i.test(rawRoom) || rawRoom === "-";
          const slot = {
            course: courseName,
            day: dayCount,
            date: null,
            time: parseCsvTimeRange(tv[0]),
            room: unassigned ? "-" : rawRoom,
            audience: "CSE 5th Sem Sec-A",
            capacity: unassigned ? 0 : getRoomCapacity(rawRoom),
            user: null,
            bookingId: null,
            ownerEmail: null
          };
          courseSlots.push(slot);
          if (!unassigned) booked.push({ ...slot });
        }
      }
    }
    for (; i < fields.length; i++) {
      const cell = fields[i].trim();
      if (cell !== "-" && cell !== '-\"') {
        for (const tut of cell.split(";")) {
          const parts = tut.split("$");
          if (parts.length < 3) continue;
          const tutRooms = parts[2].split("/");
          for (const tr of tutRooms) {
            const rawRoom = tr.replace(/\"/g, " ").trim();
            const unassigned = !rawRoom || /^unassigned$/i.test(rawRoom) || rawRoom === "-";
            const slot = {
              course: courseName,
              day: Number(parts[0].trim()),
              date: null,
              time: parseCsvTimeRange(parts[1]),
              room: unassigned ? "-" : rawRoom,
              audience: "CSE 5th Sem Sec-A",
              capacity: unassigned ? 0 : getRoomCapacity(rawRoom),
              user: null,
              bookingId: null,
              ownerEmail: null
            };
            courseSlots.push(slot);
            if (!unassigned) booked.push({ ...slot });
          }
        }
      }
    }
  }

  const courses = [];
  for (let idx = 1; idx < pcLines.length; idx++) {
    const fields = pcLines[idx].split(";");
    if (fields.length < 3) continue;
    const code = fields[0].replace(/\"/g, " ").trim();
    const courseName = fields[1].trim();
    const instructor = fields[2].trim();
    let type = "";
    let acronym = "";
    let credits = 0;

    for (let j = 1; j < apLines.length; j++) {
      const cols = apLines[j].split(",");
      if (cols.length >= 6 && cols[1].replace(/\"/g, "").trim().toLowerCase() === courseName.toLowerCase()) {
        type = cols[0].replace(/\"/g, "").trim();
        acronym = cols[5].trim();
        credits = Number(cols[4].trim()) || 0;
        break;
      }
    }

    const slots = courseSlots
      .filter(s => s.course === courseName)
      .map(s => ({ day: s.day, time: s.time, room: s.room }));
    const pc = fields.slice(3).map(x => x.replace(/\"/g, " ").trim()).filter(Boolean);
    courses.push({ code, course: courseName, instructor, type, acronym, credits, slots, pc });
  }

  return { courses, booked };
}

function buildSeedAccounts(courses) {
  const admins = [];
  const faculties = [];
  const students = [];
  if (!process.env.SEED_ACCOUNTS_JSON) {
    return { admins, faculties, students };
  }
  try {
    const parsed = JSON.parse(process.env.SEED_ACCOUNTS_JSON);
    if (!Array.isArray(parsed)) return { admins, faculties, students };
    const mandatoryNames = courses.filter(c => c.type === "Mandatory").map(c => c.course);
    for (const acc of parsed) {
      if (!acc || !acc.email || !acc.password || !acc.userType) continue;
      const role = acc.userType === "Admin" ? "HOD" : acc.userType;
      if (role === "HOD") {
        admins.push({
          name: safeStr(acc.name),
          email: safeStr(acc.email),
          password: safeStr(acc.password),
          userType: "HOD",
          idNo: safeStr(acc.idNo),
          program: "",
          branch: "",
          rollNo: ""
        });
      } else if (role === "Faculty") {
        faculties.push({
          name: safeStr(acc.name),
          email: safeStr(acc.email),
          password: safeStr(acc.password),
          userType: "Faculty",
          idNo: safeStr(acc.idNo),
          program: "",
          branch: "",
          rollNo: ""
        });
      } else if (role === "Student") {
        students.push({
          name: safeStr(acc.name),
          email: safeStr(acc.email),
          password: safeStr(acc.password),
          userType: "Student",
          program: safeStr(acc.program),
          branch: safeStr(acc.branch),
          rollNo: safeStr(acc.rollNo),
          idNo: "",
          registeredCourseNames: Array.isArray(acc.registeredCourseNames) ? acc.registeredCourseNames : [...mandatoryNames]
        });
      }
    }
  } catch (e) {
    console.warn("Invalid SEED_ACCOUNTS_JSON ignored:", e.message);
  }
  return { admins, faculties, students };
}

function createInitialState() {
  const { courses, booked } = parseInitialCatalogAndTimetable();
  const seeded = buildSeedAccounts(courses);
  return {
    admins: seeded.admins,
    faculties: seeded.faculties,
    students: seeded.students,
    booked,
    requests: [],
    history: [],
    courses
  };
}

let memoryState = null;

async function kvGet(key) {
  if (!KV_URL || !KV_TOKEN) return null;
  const res = await fetch(`${KV_URL.replace(/\/$/, "")}/get/${encodeURIComponent(key)}`, {
    headers: { Authorization: `Bearer ${KV_TOKEN}` }
  });
  if (!res.ok) throw new Error(`KV read failed (${res.status})`);
  const data = await res.json();
  if (!data || data.result == null) return null;
  return typeof data.result === "string" ? JSON.parse(data.result) : data.result;
}

async function kvSet(key, value) {
  if (!KV_URL || !KV_TOKEN) return false;
  const res = await fetch(`${KV_URL.replace(/\/$/, "")}/set/${encodeURIComponent(key)}`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${KV_TOKEN}`,
      "Content-Type": "application/json"
    },
    body: JSON.stringify(JSON.stringify(value))
  });
  if (!res.ok) throw new Error(`KV write failed (${res.status})`);
  return true;
}

async function loadState() {
  if (KV_URL && KV_TOKEN) {
    try {
      const remote = await kvGet(KV_STATE_KEY);
      if (remote && Array.isArray(remote.courses)) {
        memoryState = remote;
        return memoryState;
      }
      const fresh = createInitialState();
      await kvSet(KV_STATE_KEY, fresh);
      memoryState = fresh;
      return memoryState;
    } catch (err) {
      console.warn("KV fallback to memory/tmp:", err.message);
    }
  }

  if (memoryState) return memoryState;

  try {
    if (fs.existsSync(TMP_STATE_FILE)) {
      const parsed = JSON.parse(fs.readFileSync(TMP_STATE_FILE, "utf8"));
      if (parsed && Array.isArray(parsed.courses)) {
        memoryState = parsed;
        return memoryState;
      }
    }
  } catch (e) {
    // ignore corrupt tmp cache
  }

  memoryState = createInitialState();
  return memoryState;
}

async function saveState(state) {
  memoryState = state;
  if (KV_URL && KV_TOKEN) {
    try {
      await kvSet(KV_STATE_KEY, state);
      return;
    } catch (err) {
      console.warn("KV write error:", err.message);
    }
  }
  try {
    fs.writeFileSync(TMP_STATE_FILE, JSON.stringify(state), "utf8");
  } catch (e) {
    // non-writable /tmp safeguard
  }
}

function signSession(payload) {
  const data = Buffer.from(JSON.stringify(payload), "utf8").toString("base64url");
  const sig = crypto.createHmac("sha256", AUTH_SECRET).update(data).digest("base64url");
  return `${data}.${sig}`;
}

function verifySession(token) {
  if (!token || typeof token !== "string") return null;
  const dot = token.indexOf(".");
  if (dot <= 0) return null;
  const data = token.slice(0, dot);
  const sig = token.slice(dot + 1);
  const expected = crypto.createHmac("sha256", AUTH_SECRET).update(data).digest("base64url");
  const a = Buffer.from(sig);
  const b = Buffer.from(expected);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null;
  try {
    const parsed = JSON.parse(Buffer.from(data, "base64url").toString("utf8"));
    if (!parsed || !parsed.email || !parsed.role) return null;
    if (parsed.exp && Date.now() > parsed.exp) return null;
    return parsed;
  } catch (e) {
    return null;
  }
}

function emailExists(state, email) {
  const target = safeStr(email).trim().toLowerCase();
  return (
    state.admins.some(u => safeStr(u.email).trim().toLowerCase() === target) ||
    state.faculties.some(u => safeStr(u.email).trim().toLowerCase() === target) ||
    state.students.some(u => safeStr(u.email).trim().toLowerCase() === target)
  );
}

function findUser(state, email, password, roleHint) {
  const target = safeStr(email).trim().toLowerCase();
  const match = u => safeStr(u.email).trim().toLowerCase() === target && safeStr(u.password) === safeStr(password);
  if (roleHint === "HOD" || roleHint === "Admin") {
    return state.admins.find(match) || null;
  }
  if (roleHint === "Faculty") {
    return state.faculties.find(match) || null;
  }
  if (roleHint === "Student") {
    return state.students.find(match) || null;
  }
  return (
    state.admins.find(match) ||
    state.faculties.find(match) ||
    state.students.find(match) ||
    null
  );
}

function rehydrateSessionUserIfMissing(state, session) {
  let actor = findUser(state, session.email, session.password, session.role);
  if (actor || !session.snapshot) return actor;
  const snap = session.snapshot;
  const role = session.role === "Admin" ? "HOD" : session.role;
  const entry = {
    name: safeStr(snap.name),
    email: safeStr(session.email),
    password: safeStr(session.password),
    userType: role,
    program: safeStr(snap.program),
    branch: safeStr(snap.branch),
    rollNo: safeStr(snap.rollNo),
    idNo: safeStr(snap.idNo)
  };
  if (role === "HOD") {
    state.admins.push(entry);
    return entry;
  }
  if (role === "Faculty") {
    state.faculties.push(entry);
    return entry;
  }
  entry.registeredCourseNames = state.courses.filter(c => c.type === "Mandatory").map(c => c.course);
  state.students.push(entry);
  return entry;
}

function recordBookingHistory(state, r, ownerEmail, ownerRole, status) {
  if (!r.bookingId) r.bookingId = crypto.randomUUID();
  const email = safeStr(ownerEmail || r.ownerEmail).trim().toLowerCase();
  const today = todayIso();
  state.history.push({
    id: r.bookingId,
    ownerEmail: email,
    ownerRole: safeStr(ownerRole),
    room: safeStr(r.room),
    purpose: safeStr(r.course),
    audience: safeStr(r.audience),
    slotDate: safeStr(r.date),
    timeSlot: safeStr(r.time),
    status,
    bookedOnDate: today,
    updatedOnDate: today,
    displayUser: safeStr(r.user)
  });
}

function updateBookingHistoryStatus(state, r, newStatus) {
  if (!r) return;
  const today = todayIso();
  let updated = false;
  for (let i = state.history.length - 1; i >= 0; i--) {
    const rec = state.history[i];
    const idMatch = r.bookingId && rec.id === r.bookingId;
    const tupleMatch =
      safeStr(rec.room) === safeStr(r.room) &&
      safeStr(rec.slotDate) === safeStr(r.date) &&
      safeStr(rec.timeSlot) === safeStr(r.time) &&
      safeStr(rec.purpose) === safeStr(r.course);
    if (idMatch || tupleMatch) {
      rec.status = newStatus;
      rec.updatedOnDate = today;
      updated = true;
      break;
    }
  }
  if (!updated) {
    state.history.push({
      id: r.bookingId || crypto.randomUUID(),
      ownerEmail: safeStr(r.ownerEmail).trim().toLowerCase(),
      ownerRole: safeStr(r.user).includes("Student") ? "Student" : "Staff",
      room: safeStr(r.room),
      purpose: safeStr(r.course),
      audience: safeStr(r.audience),
      slotDate: safeStr(r.date),
      timeSlot: safeStr(r.time),
      status: newStatus,
      bookedOnDate: today,
      updatedOnDate: today,
      displayUser: safeStr(r.user)
    });
  }
}

function pruneExpiredRequests(state) {
  const nowMs = Date.now();
  let changed = false;
  for (let i = state.requests.length - 1; i >= 0; i--) {
    const r = state.requests[i];
    if (r.date) {
      const slotMs = parseDmyToMs(r.date);
      if (slotMs != null) {
        const diffDays = Math.trunc((nowMs - slotMs) / (1000 * 60 * 60 * 24));
        if (diffDays >= 5) {
          state.requests.splice(i, 1);
          changed = true;
        }
      }
    }
  }
  return changed;
}

function belongsToUser(rec, profile) {
  if (!profile) return false;
  const email = safeStr(profile.email).trim().toLowerCase();
  if (email && rec.ownerEmail) {
    return email === rec.ownerEmail;
  }
  const roll = safeStr(profile.rollNo).trim();
  const name = safeStr(profile.name).trim();
  if (roll && safeStr(rec.displayUser).includes(roll)) return true;
  return Boolean(name && safeStr(rec.displayUser).includes(name));
}

function getBookingsForUserToday(state, profile) {
  const iso = todayIso();
  const [y, m, d] = iso.split("-");
  const dmy = `${d}-${m}-${y}`;
  const out = [];
  for (let i = state.history.length - 1; i >= 0; i--) {
    const rec = state.history[i];
    if (!belongsToUser(rec, profile)) continue;
    if (rec.slotDate === dmy || rec.bookedOnDate === iso || rec.updatedOnDate === iso) {
      out.push(rec);
    }
  }
  return out;
}

function getBookingsHistoryPastMonth(state, profile) {
  const cutoff = addMonthsIso(todayIso(), -1);
  const out = [];
  for (let i = state.history.length - 1; i >= 0; i--) {
    const rec = state.history[i];
    if (!belongsToUser(rec, profile)) continue;
    if (!rec.bookedOnDate || rec.bookedOnDate >= cutoff) {
      out.push(rec);
    }
  }
  return out;
}

function getStudentRegisteredCourses(state, student) {
  if (!student) return [];
  const names = Array.isArray(student.registeredCourseNames) ? student.registeredCourseNames : [];
  return names
    .map(n => state.courses.find(c => c.course.trim().toLowerCase() === safeStr(n).trim().toLowerCase()))
    .filter(Boolean);
}

module.exports = {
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
  getStudentRegisteredCourses,
  resetMemoryState() {
    memoryState = null;
  }
};
