const PORTAL_TZ = process.env.PORTAL_TZ || "Asia/Kolkata";

const SEMINAR_ROOMS = Object.freeze(["SR 1"]);
const BLDG1_SMART_ROOMS = Object.freeze([
  "LH 111", "LH 112", "LH 113",
  "LH 121", "LH 122", "LH 123",
  "LH 131", "LH 132", "LH 133"
]);
const BLDG2_ROOMS = Object.freeze([
  "LH 231", "LH 232", "LH 233", "LH 234", "LH 235", "LH 236"
]);
const LAB_ROOMS = Object.freeze([
  "LB 1", "LB 2", "LB 3", "LB 4", "LB 5", "LB 6", "LB 7",
  "LB 8", "LB 9", "LB 10", "LB 11", "LB 12", "LB 13", "LB 14"
]);
const ALL_ROOMS = Object.freeze([
  ...SEMINAR_ROOMS,
  ...BLDG1_SMART_ROOMS,
  ...BLDG2_ROOMS,
  ...LAB_ROOMS
]);

const EMAIL_PATTERN = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

function safeStr(s) {
  return s == null ? "" : String(s);
}

function isValidEmail(email) {
  return typeof email === "string" && EMAIL_PATTERN.test(email.trim());
}

function buildMeta() {
  return {
    roles: ["HOD", "Faculty", "Student"],
    programs: ["B.Tech", "M.Tech", "Ph.D", "MBA", "BBA", "BCA", "Diploma"],
    branches: ["CSE", "CST", "IT", "CSE AI&ML", "Mechanical", "Civil", "ECE", "EEE"],
    roomsByCapacity: {
      all: ALL_ROOMS,
      "Seminar Room (SR 1)": SEMINAR_ROOMS,
      "Building 1 Smart Classrooms": BLDG1_SMART_ROOMS,
      "Building 2 Classrooms": BLDG2_ROOMS,
      "Labs (LB 1 - LB 14)": LAB_ROOMS
    },
    capacityFilters: [
      "All Rooms",
      "Seminar Room (SR 1)",
      "Building 1 Smart Classrooms",
      "Building 2 Classrooms",
      "Labs (LB 1 - LB 14)"
    ]
  };
}

function getNowInTz(tz = PORTAL_TZ) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: tz,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23"
  }).formatToParts(new Date());
  const map = {};
  for (const p of parts) {
    if (p.type !== "literal") map[p.type] = p.value;
  }
  const hh = Number(map.hour) === 24 ? 0 : Number(map.hour);
  const mm = Number(map.minute);
  return {
    iso: `${map.year}-${map.month}-${map.day}`,
    minutes: hh * 60 + mm
  };
}

function todayIso() {
  return getNowInTz().iso;
}

function isValidCalendarDate(y, m, d) {
  if (!Number.isInteger(y) || !Number.isInteger(m) || !Number.isInteger(d)) return false;
  if (m < 1 || m > 12 || d < 1 || d > 31) return false;
  const dt = new Date(Date.UTC(y, m - 1, d));
  return dt.getUTCFullYear() === y && dt.getUTCMonth() === m - 1 && dt.getUTCDate() === d;
}

function parseFlexibleDate(raw) {
  const s = safeStr(raw).trim();
  if (!s) return null;
  let m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s);
  if (m) {
    const y = Number(m[1]), mo = Number(m[2]), d = Number(m[3]);
    return isValidCalendarDate(y, mo, d) ? s : null;
  }
  m = /^(\d{2})-(\d{2})-(\d{4})$/.exec(s);
  if (m) {
    const d = Number(m[1]), mo = Number(m[2]), y = Number(m[3]);
    if (!isValidCalendarDate(y, mo, d)) return null;
    return `${String(y).padStart(4, "0")}-${String(mo).padStart(2, "0")}-${String(d).padStart(2, "0")}`;
  }
  return null;
}

function formatDmy(iso) {
  const [y, m, d] = iso.split("-");
  return `${d}-${m}-${y}`;
}

function parseDmyToMs(dmy) {
  const m = /^(\d{2})-(\d{2})-(\d{4})$/.exec(safeStr(dmy).trim());
  if (!m) return null;
  return Date.UTC(Number(m[3]), Number(m[2]) - 1, Number(m[1]));
}

function addDaysIso(iso, days) {
  const [y, m, d] = iso.split("-").map(Number);
  const dt = new Date(Date.UTC(y, m - 1, d + days));
  return dt.toISOString().slice(0, 10);
}

function addMonthsIso(iso, months) {
  const [y, m, d] = iso.split("-").map(Number);
  const first = new Date(Date.UTC(y, m - 1 + months, 1));
  const lastDay = new Date(Date.UTC(first.getUTCFullYear(), first.getUTCMonth() + 1, 0)).getUTCDate();
  const clamped = Math.min(d, lastDay);
  return new Date(Date.UTC(first.getUTCFullYear(), first.getUTCMonth(), clamped)).toISOString().slice(0, 10);
}

function toWeekDay(iso) {
  const [y, m, d] = iso.split("-").map(Number);
  const dow = new Date(Date.UTC(y, m - 1, d)).getUTCDay();
  return dow === 0 ? 7 : dow;
}

function formatDayLabel(day) {
  switch (Number(day)) {
    case 1: return "Mon";
    case 2: return "Tue";
    case 3: return "Wed";
    case 4: return "Thu";
    case 5: return "Fri";
    case 6: return "Sat";
    case 7: return "Sun";
    default: return "Day " + day;
  }
}

function parseTime24ToMinutes(text) {
  const s = safeStr(text).trim();
  if (!/^\d{1,2}:\d{2}$/.test(s)) return -1;
  const [hh, mm] = s.split(":").map(Number);
  if (hh < 0 || hh > 23 || mm < 0 || mm > 59) return -1;
  return hh * 60 + mm;
}

function parseTime12ToMinutes(text, meridiem) {
  if (text == null) return -1;
  let t = String(text).trim().toUpperCase();
  let m = safeStr(meridiem).trim().toUpperCase();
  if (t.endsWith("AM") || t.endsWith("PM")) {
    m = t.endsWith("AM") ? "AM" : "PM";
    t = t.slice(0, -2).trim();
  }
  if (!m) {
    return parseTime24ToMinutes(t);
  }
  if (!/^\d{1,2}:\d{2}$/.test(t)) return -1;
  const parts = t.split(":");
  let hh = Number(parts[0]);
  const mm = Number(parts[1]);
  if (hh < 1 || hh > 12 || mm < 0 || mm > 59) return -1;
  if (m === "AM") {
    if (hh === 12) hh = 0;
  } else if (m === "PM") {
    if (hh < 12) hh += 12;
  } else {
    return -1;
  }
  return hh * 60 + mm;
}

function parseHHMMToMinutes(hhmm) {
  const s = safeStr(hhmm).trim();
  if (!/^\d{3,4}$/.test(s)) return -1;
  const val = Number(s);
  const hh = Math.floor(val / 100);
  const mm = val % 100;
  if (hh < 0 || hh > 24 || mm < 0 || mm > 59) return -1;
  return hh * 60 + mm;
}

function formatTime12(totalMinutes) {
  const h24 = Math.floor(totalMinutes / 60) % 24;
  const mm = totalMinutes % 60;
  const ap = h24 >= 12 ? "PM" : "AM";
  let h12 = h24 % 12;
  if (h12 === 0) h12 = 12;
  return `${String(h12).padStart(2, "0")}:${String(mm).padStart(2, "0")} ${ap}`;
}

function formatTime24(totalMinutes) {
  return `${String(Math.floor(totalMinutes / 60)).padStart(2, "0")}${String(totalMinutes % 60).padStart(2, "0")}`;
}

function validateAdvanceBooking(dateIso, roomName, role) {
  const today = todayIso();
  const r = safeStr(roomName).trim();
  if (r.toUpperCase() === "SR 1") {
    const maxIso = addMonthsIso(today, 1);
    if (dateIso > maxIso) {
      return `Seminar Hall (SR 1) can only be booked up to 1 month in advance (max ${formatDmy(maxIso)}).`;
    }
    return null;
  }
  if (/^Faculty$/i.test(safeStr(role))) {
    const maxIso = addDaysIso(today, 5);
    if (dateIso > maxIso) {
      return `Faculty can only book rooms and labs up to 5 days in advance (max ${formatDmy(maxIso)}).`;
    }
  } else if (/^Student$/i.test(safeStr(role))) {
    const maxIso = addDaysIso(today, 3);
    if (dateIso > maxIso) {
      return `Students can only request rooms and labs up to 3 days in advance (max ${formatDmy(maxIso)}).`;
    }
  }
  return null;
}

function isSlotConflict(bookedRooms, roomName, weekDay, sDate, startMins, endMins) {
  if (!Array.isArray(bookedRooms)) return false;
  for (const r of bookedRooms) {
    if (!r.room || r.room !== roomName) continue;
    if (Number(r.day) !== Number(weekDay)) continue;
    if (r.date != null && r.date !== sDate) continue;
    if (!r.time) continue;
    const parts = String(r.time).split("-");
    if (parts.length !== 2) continue;
    const existingStart = parseHHMMToMinutes(parts[0]);
    const existingEnd = parseHHMMToMinutes(parts[1]);
    if (existingStart < 0 || existingEnd < 0) continue;
    if (startMins < existingEnd && endMins > existingStart) {
      return true;
    }
  }
  return false;
}

function parseCourseHHMM(s) {
  const str = safeStr(s).trim();
  if (!/^\d{3,4}$/.test(str)) return -1;
  const v = Number(str);
  return Math.floor(v / 100) * 60 + (v % 100);
}

function coursesConflict(a, b) {
  if (!Array.isArray(a.slots) || !Array.isArray(b.slots)) return false;
  for (const r1 of a.slots) {
    if (!r1.time) continue;
    const p1 = r1.time.split("-");
    if (p1.length !== 2) continue;
    const s1 = parseCourseHHMM(p1[0]), e1 = parseCourseHHMM(p1[1]);
    if (s1 < 0 || e1 < 0) continue;
    for (const r2 of b.slots) {
      if (Number(r1.day) !== Number(r2.day) || !r2.time) continue;
      const p2 = r2.time.split("-");
      if (p2.length !== 2) continue;
      const s2 = parseCourseHHMM(p2[0]), e2 = parseCourseHHMM(p2[1]);
      if (s2 < 0 || e2 < 0) continue;
      if (s1 < e2 && e1 > s2) return true;
    }
  }
  return false;
}

function serializeProfile(u) {
  const rawRole = safeStr(u.userType);
  const roleDisplay = rawRole.toLowerCase() === "admin" ? "HOD" : rawRole;
  return {
    name: safeStr(u.name),
    email: safeStr(u.email),
    userType: roleDisplay,
    program: safeStr(u.program),
    branch: safeStr(u.branch),
    rollNo: safeStr(u.rollNo),
    idNo: safeStr(u.idNo),
    password: safeStr(u.password)
  };
}

function serializeRoomRow(idx, r) {
  const day = Number(r.day);
  const dayLabel = formatDayLabel(day);
  const time = safeStr(r.time);
  const schedule = r.date != null
    ? `${dayLabel} · ${r.date} · ${time}`
    : `${dayLabel} · ${time}`;
  return {
    index: idx,
    room: safeStr(r.room),
    purpose: safeStr(r.course),
    day,
    dayLabel,
    date: r.date == null ? null : r.date,
    time,
    audience: safeStr(r.audience),
    schedule
  };
}

function serializeCourse(c) {
  return {
    code: safeStr(c.code),
    name: safeStr(c.course),
    type: safeStr(c.type),
    instructor: safeStr(c.instructor),
    slots: (c.slots || []).map(s => ({
      dayLabel: formatDayLabel(s.day),
      time: safeStr(s.time),
      room: safeStr(s.room)
    })),
    postConditions: (c.pc || []).filter(p => p && String(p).trim().length > 0).map(p => String(p).trim())
  };
}

module.exports = {
  PORTAL_TZ,
  ALL_ROOMS,
  safeStr,
  isValidEmail,
  buildMeta,
  getNowInTz,
  todayIso,
  parseFlexibleDate,
  formatDmy,
  parseDmyToMs,
  addDaysIso,
  addMonthsIso,
  toWeekDay,
  formatDayLabel,
  parseTime12ToMinutes,
  formatTime12,
  formatTime24,
  validateAdvanceBooking,
  isSlotConflict,
  coursesConflict,
  serializeProfile,
  serializeRoomRow,
  serializeCourse
};
