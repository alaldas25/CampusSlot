import assert from "node:assert/strict";
import fs from "node:fs";
import { createRequire } from "node:module";
import { createVercelLocalServer } from "./dev-server.mjs";

const require = createRequire(import.meta.url);
const store = require("../api/_lib/store.js");
const { addDaysIso, addMonthsIso, todayIso } = require("../api/_lib/rules.js");

// Use an isolated tmp state file so tests don't pollute local state
const tmpTestFile = "/tmp/campusslot-verify-vercel-state.json";
process.env.CAMPUSSLOT_TMP_FILE = tmpTestFile;

async function httpReq(base, reqPath, { method = "GET", body = null, token = null } = {}) {
  const headers = {};
  if (token) headers["X-Session-Token"] = token;
  if (body != null) headers["Content-Type"] = "application/json; charset=utf-8";
  const res = await fetch(`${base}${reqPath}`, {
    method,
    headers,
    body: body != null ? JSON.stringify(body) : undefined
  });
  const text = await res.text();
  let json = null;
  try { json = JSON.parse(text); } catch {}
  return { status: res.status, text, json, headers: res.headers };
}

async function run() {
  if (fs.existsSync(tmpTestFile)) fs.unlinkSync(tmpTestFile);
  store.resetMemoryState();

  const server = createVercelLocalServer();
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  const base = `http://127.0.0.1:${addr.port}`;

  try {
    // 1. Static files served from public/ matching WebPortal contracts
    const html = await httpReq(base, "/");
    assert.equal(html.status, 200);
    assert(html.text.includes("Classroom Booking Portal"), "index.html check failed");

    const spaFallback = await httpReq(base, "/explore-rooms");
    assert.equal(spaFallback.status, 200);
    assert(spaFallback.text.includes("Classroom Booking Portal"), "SPA fallback failed");

    const css = await httpReq(base, "/styles.css");
    assert.equal(css.status, 200);
    assert(css.text.includes("bottom-tabbar"));
    assert(css.text.includes("@media (max-width: 639px)"));
    assert(css.text.includes("[hidden]"));
    assert(css.text.includes('[data-theme="dark"]'));
    assert(css.text.includes("theme-toggle-btn"));

    const js = await httpReq(base, "/app.js");
    assert.equal(js.status, 200);
    assert(js.text.includes("/api/login"));
    assert(js.text.includes("theme-toggle-btn"));
    assert(js.text.includes("applyTheme"));

    const imgRes = await fetch(`${base}/images/BCET.png`);
    assert.equal(imgRes.status, 200);
    const imgBuf = await imgRes.arrayBuffer();
    assert(imgBuf.byteLength > 100000, "BCET.png size unexpected");

    // 2. Health & Meta
    const health = await httpReq(base, "/api/health");
    assert.equal(health.status, 200);
    assert.deepEqual(health.json, { ok: true });

    const meta = await httpReq(base, "/api/meta");
    assert.equal(meta.status, 200);
    assert.equal(meta.json.roomsByCapacity.all.length, 30);
    assert(meta.json.roles.includes("HOD"));
    assert(meta.json.roomsByCapacity.all.includes("SR 1"));
    assert(meta.json.roomsByCapacity.all.includes("LB 14"));

    // 3. Student & Faculty Signup
    const suStu = await httpReq(base, "/api/signup", {
      method: "POST",
      body: {
        name: "Alice Web",
        email: "alice.web@gmail.com",
        password: "pass123",
        confirmPassword: "pass123",
        userType: "Student",
        program: "MBA",
        branch: "CSE AI&ML",
        rollNo: "2026999"
      }
    });
    assert.equal(suStu.status, 200, suStu.text);
    assert.equal(suStu.json.ok, true);
    const stuToken = suStu.json.token;
    assert(stuToken, "Missing student token");
    assert(suStu.headers.get("set-cookie")?.includes("CBS_SESSION="), "Cookie missing");

    const suFac = await httpReq(base, "/api/signup", {
      method: "POST",
      body: {
        name: "Prof Bob",
        email: "bob.fac@outlook.com",
        password: "fac123",
        confirmPassword: "fac123",
        userType: "Faculty",
        idNo: "FAC-204"
      }
    });
    assert.equal(suFac.status, 200, suFac.text);
    assert.equal(suFac.json.user.idNo, "FAC-204");
    const facToken = suFac.json.token;

    // 4. Student courses & search
    const stuCourses = await httpReq(base, "/api/student/courses", { token: stuToken });
    assert.equal(stuCourses.status, 200);
    assert.equal(stuCourses.json.courses.length, 9);

    const searchRes = await httpReq(base, "/api/courses/search?q=Design", { token: stuToken });
    assert.equal(searchRes.status, 200);
    assert.equal(searchRes.json.courses.length, 5);

    const regElective = await httpReq(base, "/api/student/register", {
      method: "POST",
      token: stuToken,
      body: { courseNames: ["Artificial Intelligence"] }
    });
    assert.equal(regElective.status, 200, regElective.text);
    const stuCoursesAfter = await httpReq(base, "/api/student/courses", { token: stuToken });
    assert.equal(stuCoursesAfter.status, 200);
    assert.equal(stuCoursesAfter.json.courses.length, 10);

    const dupElective = await httpReq(base, "/api/student/register", {
      method: "POST",
      token: stuToken,
      body: { courseNames: ["Artificial Intelligence"] }
    });
    assert.equal(dupElective.status, 409);

    // 5. Operating hours, 12h validation, advance booking limits
    const today = todayIso();
    const tomorrow = addDaysIso(today, 2);

    const tooEarly = await httpReq(base, "/api/rooms/availability", {
      method: "POST",
      token: stuToken,
      body: { date: tomorrow, room: "SR 1", startTime: "08:30", startAmPm: "AM", endTime: "09:30", endAmPm: "AM" }
    });
    assert.equal(tooEarly.status, 400);
    assert(tooEarly.text.includes("9:00 AM - 5:30 PM"));

    const tooLate = await httpReq(base, "/api/rooms/availability", {
      method: "POST",
      token: stuToken,
      body: { date: tomorrow, room: "SR 1", startTime: "05:00", startAmPm: "PM", endTime: "06:00", endAmPm: "PM" }
    });
    assert.equal(tooLate.status, 400);

    const bad12h = await httpReq(base, "/api/rooms/availability", {
      method: "POST",
      token: stuToken,
      body: { date: tomorrow, room: "SR 1", startTime: "13:00", startAmPm: "PM", endTime: "02:00", endAmPm: "PM" }
    });
    assert.equal(bad12h.status, 400);

    const avail = await httpReq(base, "/api/rooms/availability", {
      method: "POST",
      token: stuToken,
      body: { date: tomorrow, room: "LB 13", startTime: "02:30", startAmPm: "PM", endTime: "04:00", endAmPm: "PM" }
    });
    assert.equal(avail.status, 200);
    assert.equal(avail.json.available, true);

    const reqBook = await httpReq(base, "/api/rooms/book", {
      method: "POST",
      token: stuToken,
      body: { date: tomorrow, room: "LB 13", startTime: "02:30", startAmPm: "PM", endTime: "04:00", endAmPm: "PM", purpose: "Mobile Club Sync", audience: "All" }
    });
    assert.equal(reqBook.status, 200);
    assert(reqBook.text.includes("sent to HOD"));

    const day4 = addDaysIso(today, 4);
    const stuOver3 = await httpReq(base, "/api/rooms/book", {
      method: "POST",
      token: stuToken,
      body: { date: day4, room: "LB 2", startTime: "10:00", endTime: "11:00", purpose: "Too Far", audience: "All" }
    });
    assert.equal(stuOver3.status, 400);
    assert(stuOver3.text.includes("3 days in advance"));

    const day15 = addDaysIso(today, 15);
    const stuSr1Ok = await httpReq(base, "/api/rooms/book", {
      method: "POST",
      token: stuToken,
      body: { date: day15, room: "SR 1", startTime: "10:00", endTime: "11:00", purpose: "Seminar Talk", audience: "All" }
    });
    assert.equal(stuSr1Ok.status, 200);

    const month2 = addMonthsIso(today, 2);
    const sr1Over1Mo = await httpReq(base, "/api/rooms/book", {
      method: "POST",
      token: stuToken,
      body: { date: month2, room: "SR 1", startTime: "10:00", endTime: "11:00", purpose: "Too Late", audience: "All" }
    });
    assert.equal(sr1Over1Mo.status, 400);
    assert(sr1Over1Mo.text.includes("1 month in advance"));

    const day6 = addDaysIso(today, 6);
    const facOver5 = await httpReq(base, "/api/rooms/book", {
      method: "POST",
      token: facToken,
      body: { date: day6, room: "LH 111", startTime: "10:00", endTime: "11:00", purpose: "Fac Over5", audience: "CSE" }
    });
    assert.equal(facOver5.status, 400);
    assert(facOver5.text.includes("5 days in advance"));

    const facDay4Ok = await httpReq(base, "/api/rooms/book", {
      method: "POST",
      token: facToken,
      body: { date: day4, room: "LH 111", startTime: "10:00", endTime: "11:00", purpose: "Fac Valid", audience: "CSE" }
    });
    assert.equal(facDay4Ok.status, 200);
    assert(facDay4Ok.text.includes("Slot booked"));

    // 6. HOD signup, approve, inspect events, cancel booking & cancel request
    const suAd = await httpReq(base, "/api/signup", {
      method: "POST",
      body: { name: "HOD Web", email: "hod.web@yahoo.com", password: "admin123", confirmPassword: "admin123", userType: "HOD", idNo: "HOD-001" }
    });
    assert.equal(suAd.status, 200);
    assert.equal(suAd.json.user.userType, "HOD");
    const adToken = suAd.json.token;

    const reqList = await httpReq(base, "/api/requests", { token: adToken });
    assert.equal(reqList.status, 200);
    assert(reqList.text.includes("Mobile Club Sync"));

    const accept = await httpReq(base, "/api/requests/accept", {
      method: "POST",
      token: adToken,
      body: { indices: [0] }
    });
    assert.equal(accept.status, 200);
    assert(accept.text.includes("Approved 1"));

    const events = await httpReq(base, "/api/events", { token: stuToken });
    assert.equal(events.status, 200);
    assert(events.text.includes("Mobile Club Sync"));

    const bookings = await httpReq(base, "/api/bookings", { token: adToken });
    assert.equal(bookings.status, 200);
    const mobRow = bookings.json.bookings.find(b => b.purpose === "Mobile Club Sync");
    assert(mobRow, "Approved booking missing from /api/bookings");

    const cancel = await httpReq(base, "/api/bookings/cancel", {
      method: "POST",
      token: adToken,
      body: { indices: [mobRow.index] }
    });
    assert.equal(cancel.status, 200);
    assert(cancel.text.includes("Cancelled 1"));

    const reqBook2 = await httpReq(base, "/api/rooms/book", {
      method: "POST",
      token: stuToken,
      body: { date: tomorrow, room: "LB 1", startTime: "10:00", endTime: "11:00", purpose: "Cancel Req Test", audience: "All" }
    });
    assert.equal(reqBook2.status, 200);

    const cancelReq = await httpReq(base, "/api/requests/cancel", {
      method: "POST",
      token: adToken,
      body: { indices: [0] }
    });
    assert.equal(cancelReq.status, 200);
    assert(cancelReq.text.includes("Cancelled 1"));

    // 7. History & case-insensitive login + stateless cold-start check
    const stuToday = await httpReq(base, "/api/bookings/today", { token: stuToken });
    assert.equal(stuToday.status, 200);
    assert(stuToday.text.includes('"Cancelled"'));

    const stuHist = await httpReq(base, "/api/bookings/history", { token: stuToken });
    assert.equal(stuHist.status, 200);
    assert(stuHist.text.includes('"Cancelled"'));

    const loginRes = await httpReq(base, "/api/login", {
      method: "POST",
      body: { email: "ALICE.WEB@GMAIL.COM", password: "pass123" }
    });
    assert.equal(loginRes.status, 200);
    assert.equal(loginRes.json.user.name, "Alice Web");

    // Simulate cold start across Vercel lambda instances -> stateless HMAC token must keep /api/me working
    store.resetMemoryState();
    const meCold = await httpReq(base, "/api/me", { token: stuToken });
    assert.equal(meCold.status, 200);
    assert.equal(meCold.json.user.email, "alice.web@gmail.com");

    const logoutRes = await httpReq(base, "/api/logout", { method: "POST", token: stuToken, body: {} });
    assert.equal(logoutRes.status, 200);
    assert.deepEqual(logoutRes.json, { ok: true });

    console.log("VERCEL_FULL_STACK_VERIFIED_PASSED");
  } finally {
    server.close();
    if (fs.existsSync(tmpTestFile)) fs.unlinkSync(tmpTestFile);
  }
}

run().catch((err) => {
  console.error(err);
  process.exit(1);
});
