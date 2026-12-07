(function () {
  "use strict";

  var appEl = document.getElementById("app");
  var modalRoot = document.getElementById("modal-root");
  var toastRoot = document.getElementById("toast-root");

  var state = {
    view: "landing", // landing | explore | room-detail | my-bookings | how-it-works | login | signup | dashboard
    user: null,
    meta: null,
    activeTab: "profile",
    tabHistory: [],
    courseResults: [],
    selectedRoomCode: null,
    bookingDraft: { date: "", room: "", capFilter: "All Rooms", startTime: "09:30", startAmPm: "AM", endTime: "11:10", endAmPm: "AM" }
  };

  var ICONS = {
    gradCap: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 10v6M2 10l10-5 10 5-10 5z"/><path d="M6 12v5c3 3 9 3 12 0v-5"/></svg>',
    menu: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/></svg>',
    close: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>',
    profile: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="4"/><path d="M20 21a8 8 0 0 0-16 0"/></svg>',
    book: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="3"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/><line x1="12" y1="14" x2="12" y2="18"/><line x1="10" y1="16" x2="14" y2="16"/></svg>',
    availability: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7"/><line x1="21" y1="21" x2="16.65" y2="16.65"/><polyline points="8 11 10 13 14 9"/></svg>',
    cancel: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="3"/><line x1="9" y1="9" x2="15" y2="15"/><line x1="15" y1="9" x2="9" y2="15"/></svg>',
    requests: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 4h16v12H5.17L4 17.17V4z"/><polyline points="9 10 11 12 15 8"/></svg>',
    courses: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>',
    search: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>',
    events: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>',
    bookings: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="3"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/><polyline points="9 15 11 17 15 13"/></svg>',
    logout: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/></svg>',
    sun: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><line x1="12" y1="2" x2="12" y2="4"/><line x1="12" y1="20" x2="12" y2="22"/><line x1="4.93" y1="4.93" x2="6.34" y2="6.34"/><line x1="17.66" y1="17.66" x2="19.07" y2="19.07"/><line x1="2" y1="12" x2="4" y2="12"/><line x1="20" y1="12" x2="22" y2="12"/><line x1="4.93" y1="19.07" x2="6.34" y2="17.66"/><line x1="17.66" y1="6.34" x2="19.07" y2="4.93"/></svg>',
    moon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>',
    back: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/></svg>',
    arrowRight: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>',
    checkCircle: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>',
    alertCircle: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>',
    eye: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>',
    eyeOff: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94"/><path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19"/><line x1="1" y1="1" x2="23" y2="23"/></svg>',
    monitor: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/></svg>',
    chalkboard: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20l4-4 4 4"/><line x1="7" y1="9" x2="13" y2="9"/><line x1="7" y1="12" x2="11" y2="12"/></svg>',
    clock: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>',
    shield: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>'
  };

  var DEFAULT_CAP_FILTERS = [
    "All Rooms",
    "Seminar Room (SR 1)",
    "Building 1 Smart Classrooms",
    "Building 2 Classrooms",
    "Labs (LB 1 - LB 14)"
  ];

  var DEFAULT_ALL_ROOMS = [
    "SR 1",
    "LH 111", "LH 112", "LH 113",
    "LH 121", "LH 122", "LH 123",
    "LH 131", "LH 132", "LH 133",
    "LH 231", "LH 232", "LH 233", "LH 234", "LH 235", "LH 236",
    "LB 1", "LB 2", "LB 3", "LB 4", "LB 5", "LB 6", "LB 7",
    "LB 8", "LB 9", "LB 10", "LB 11", "LB 12", "LB 13", "LB 14"
  ];

  var PRESET_SLOTS = [
    { label: "09:00 AM – 10:30 AM", startTime: "09:00", startAmPm: "AM", endTime: "10:30", endAmPm: "AM" },
    { label: "10:30 AM – 12:00 PM", startTime: "10:30", startAmPm: "AM", endTime: "12:00", endAmPm: "PM" },
    { label: "12:00 PM – 01:30 PM", startTime: "12:00", startAmPm: "PM", endTime: "01:30", endAmPm: "PM" },
    { label: "02:00 PM – 03:30 PM", startTime: "02:00", startAmPm: "PM", endTime: "03:30", endAmPm: "PM" },
    { label: "03:30 PM – 05:30 PM", startTime: "03:30", startAmPm: "PM", endTime: "05:30", endAmPm: "PM" }
  ];

  var liveClockTimer = null;

  /* ---------------- Theme Management ---------------- */
  function getStoredTheme() {
    try {
      return localStorage.getItem("campusSlotTheme") === "light" ? "light" : "dark";
    } catch (e) {
      return "dark";
    }
  }

  function themeToggleInnerHtml(dark) {
    return dark ? ICONS.moon : ICONS.sun;
  }

  function applyTheme(theme) {
    var dark = theme !== "light";
    document.documentElement.setAttribute("data-theme", dark ? "dark" : "light");
    try {
      localStorage.setItem("campusSlotTheme", dark ? "dark" : "light");
    } catch (e) { }
    var btn = document.getElementById("theme-toggle-btn");
    if (btn) {
      btn.setAttribute("aria-checked", dark ? "true" : "false");
      btn.title = dark ? "Switch to Light Crimson theme" : "Switch to Obsidian Black & Crimson theme";
      btn.innerHTML = themeToggleInnerHtml(dark);
    }
  }

  applyTheme(getStoredTheme());

  /* ---------------- Utilities & Helpers ---------------- */
  function esc(str) {
    if (str == null) return "";
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function initials(name) {
    var s = (name || "").trim();
    if (!s) return "U";
    var parts = s.split(/\s+/);
    if (parts.length === 1) return parts[0].slice(0, 1).toUpperCase();
    return (parts[0].slice(0, 1) + parts[parts.length - 1].slice(0, 1)).toUpperCase();
  }

  function todayIso() {
    var d = new Date();
    var m = String(d.getMonth() + 1).padStart(2, "0");
    var day = String(d.getDate()).padStart(2, "0");
    return d.getFullYear() + "-" + m + "-" + day;
  }

  function getRoomsByCapacity() {
    if (state.meta && state.meta.roomsByCapacity && state.meta.roomsByCapacity.all) {
      return state.meta.roomsByCapacity;
    }
    return {
      all: DEFAULT_ALL_ROOMS,
      "Seminar Room (SR 1)": ["SR 1"],
      "Building 1 Smart Classrooms": ["LH 111", "LH 112", "LH 113", "LH 121", "LH 122", "LH 123", "LH 131", "LH 132", "LH 133"],
      "Building 2 Classrooms": ["LH 231", "LH 232", "LH 233", "LH 234", "LH 235", "LH 236"],
      "Labs (LB 1 - LB 14)": ["LB 1", "LB 2", "LB 3", "LB 4", "LB 5", "LB 6", "LB 7", "LB 8", "LB 9", "LB 10", "LB 11", "LB 12", "LB 13", "LB 14"]
    };
  }

  function roomMetaFor(code) {
    if (code === "SR 1") {
      return {
        code: code,
        category: "Seminar Room (SR 1)",
        type: "Seminar Hall",
        building: "Main Academic Block",
        floor: "Ground Level",
        advance: "Up to 1 Month Advance",
        advanceKey: "1month",
        icon: "gradCap",
        facilities: ["Auditorium Seating", "Stage & Podium", "AV Projector", "Sound System"],
        description: "Central seminar hall reserved for guest talks, workshops, department orientations, and special campus gatherings."
      };
    }
    if (code.indexOf("LB ") === 0) {
      return {
        code: code,
        category: "Labs (LB 1 - LB 14)",
        type: "Computer Laboratory",
        building: "Computing Block",
        floor: "Lab Wing",
        advance: "Students 3d · Faculty 5d",
        advanceKey: "standard",
        icon: "monitor",
        facilities: ["Desktop Workstations", "Campus LAN", "Projector Display", "Lab Power Backup"],
        description: "Dedicated computing laboratory equipped for programming practicals, coding workshops, and technical assessments."
      };
    }
    if (code.indexOf("LH 2") === 0) {
      return {
        code: code,
        category: "Building 2 Classrooms",
        type: "Lecture Hall",
        building: "Building 2",
        floor: "Academic Floor 2",
        advance: "Students 3d · Faculty 5d",
        advanceKey: "standard",
        icon: "chalkboard",
        facilities: ["Projector & Screen", "Whiteboard", "Lecture Audio", "Wi-Fi Access"],
        description: "Spacious academic classroom in Building 2 suited for regular lectures, tutorials, and club discussions."
      };
    }
    return {
      code: code,
      category: "Building 1 Smart Classrooms",
      type: "Smart Classroom",
      building: "Building 1",
      floor: "Academic Block 1",
      advance: "Students 3d · Faculty 5d",
      advanceKey: "standard",
      icon: "chalkboard",
      facilities: ["Smart Display", "Digital Podium", "Projector", "Campus Wi-Fi"],
      description: "Smart lecture hall in Building 1 designed for interactive classes, presentations, and academic sessions."
    };
  }

  function api(url, opts) {
    var cfg = Object.assign({
      method: "GET",
      credentials: "same-origin",
      headers: {}
    }, opts || {});
    if (cfg.body && typeof cfg.body !== "string") {
      cfg.headers["Content-Type"] = "application/json";
      cfg.body = JSON.stringify(cfg.body);
    }
    return fetch(url, cfg).then(function (resp) {
      return resp.json().catch(function () { return { ok: false, error: "Unexpected server response." }; }).then(function (data) {
        if (!resp.ok || data.ok === false) {
          var err = new Error(data.error || ("Request failed (" + resp.status + ")"));
          err.status = resp.status;
          throw err;
        }
        return data;
      });
    });
  }

  function showToast(msg, type) {
    if (!toastRoot || !msg) return;
    var el = document.createElement("div");
    el.className = "cs-toast cs-toast-" + (type || "info");
    el.setAttribute("role", "status");
    el.innerHTML = '<span>' + esc(msg) + '</span>' +
      '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" aria-label="Dismiss">&times;</button>';
    var closeBtn = el.querySelector("button");
    function remove() {
      if (el.parentNode) el.parentNode.removeChild(el);
    }
    closeBtn.onclick = remove;
    toastRoot.appendChild(el);
    setTimeout(remove, 3800);
  }

  function setStatus(el, msg, type) {
    if (!el) return;
    if (!msg) {
      el.hidden = true;
      el.innerHTML = "";
      el.className = "status-banner";
      return;
    }
    var icon = type === "success" ? ICONS.checkCircle : ICONS.alertCircle;
    el.className = "status-banner status-" + (type || "info");
    el.innerHTML = icon + '<span>' + esc(msg) + '</span>';
    el.hidden = false;
  }

  function statusBadgeHtml(status) {
    var cls = status === "Accepted" ? "cs-badge-success"
      : (status === "Cancelled" ? "cs-badge-error" : "cs-badge-warning");
    return '<span class="cs-badge ' + cls + '"><span class="cs-dot" aria-hidden="true"></span>' + esc(status || "Pending") + '</span>';
  }

  function bindTimeColonFilter(inputEl) {
    if (!inputEl) return;
    inputEl.addEventListener("input", function () {
      var raw = inputEl.value.replace(/[^0-9:]/g, "");
      var colonIdx = raw.indexOf(":");
      if (colonIdx !== -1) {
        var hrs = raw.slice(0, colonIdx).slice(0, 2);
        var mins = raw.slice(colonIdx + 1).replace(/:/g, "").slice(0, 2);
        raw = hrs + ":" + mins;
      } else {
        raw = raw.slice(0, 2);
      }
      if (inputEl.value !== raw) {
        inputEl.value = raw;
      }
    });
  }

  function wirePasswordEye(btnId, inputId) {
    var btn = document.getElementById(btnId);
    var inp = document.getElementById(inputId);
    if (!btn || !inp) return;
    btn.onclick = function () {
      var showing = inp.type === "text";
      inp.type = showing ? "password" : "text";
      btn.innerHTML = showing ? ICONS.eye : ICONS.eyeOff;
      btn.setAttribute("aria-label", showing ? "Show password" : "Hide password");
    };
  }

  function openConfirmModal(opts) {
    modalRoot.hidden = false;
    var kvHtml = "";
    if (opts.kvRows && opts.kvRows.length) {
      kvHtml = '<div class="modal-kv-list">' +
        opts.kvRows.map(function (r) {
          return '<div class="modal-kv-item"><span>' + esc(r[0]) + '</span><strong>' + esc(r[1]) + '</strong></div>';
        }).join("") +
        '</div>';
    }
    modalRoot.innerHTML =
      '<div class="modal-sheet" role="dialog" aria-modal="true">' +
      '<h3>' + esc(opts.title || "Confirm Action") + '</h3>' +
      '<p>' + esc(opts.message || "") + '</p>' +
      kvHtml +
      '<div class="modal-actions">' +
      '<button type="button" class="cs-btn cs-btn-secondary" id="modal-cancel">' + esc(opts.cancelLabel || "Cancel") + '</button>' +
      '<button type="button" class="cs-btn ' + (opts.confirmCls || "cs-btn-primary") + '" id="modal-confirm">' + esc(opts.confirmLabel || "Confirm") + '</button>' +
      '</div>' +
      '</div>';
    document.getElementById("modal-cancel").onclick = closeModal;
    document.getElementById("modal-confirm").onclick = function () {
      closeModal();
      if (opts.onConfirm) opts.onConfirm();
    };
    modalRoot.onclick = function (ev) {
      if (ev.target === modalRoot) closeModal();
    };
  }

  function openDetailsModal(title, rows) {
    modalRoot.hidden = false;
    modalRoot.innerHTML =
      '<div class="modal-sheet" role="dialog" aria-modal="true">' +
      '<h3>' + esc(title) + '</h3>' +
      '<div class="modal-kv-list">' +
      rows.map(function (r) {
        return '<div class="modal-kv-item"><span>' + esc(r[0]) + '</span><strong>' + esc(r[1]) + '</strong></div>';
      }).join("") +
      '</div>' +
      '<button type="button" class="cs-btn cs-btn-primary cs-btn-block" id="modal-close-ok">Close</button>' +
      '</div>';
    document.getElementById("modal-close-ok").onclick = closeModal;
    modalRoot.onclick = function (ev) {
      if (ev.target === modalRoot) closeModal();
    };
  }

  function closeModal() {
    modalRoot.hidden = true;
    modalRoot.innerHTML = "";
  }

  function paginateList(list, page, pageSize) {
    var total = list.length;
    var totalPages = Math.max(1, Math.ceil(total / pageSize));
    var cur = Math.min(Math.max(1, page), totalPages);
    var start = (cur - 1) * pageSize;
    return { items: list.slice(start, start + pageSize), page: cur, totalPages: totalPages, total: total };
  }

  function renderPaginationBar(hostEl, pState, onChange) {
    if (!hostEl) return;
    if (pState.totalPages <= 1) {
      hostEl.innerHTML = pState.total > 0 ? '<div class="cs-pagination"><span>Showing ' + pState.total + ' item(s)</span></div>' : '';
      return;
    }
    hostEl.innerHTML =
      '<div class="cs-pagination">' +
      '<span>Page ' + pState.page + ' of ' + pState.totalPages + ' (' + pState.total + ' total)</span>' +
      '<div class="cs-page-btns">' +
      '<button type="button" class="cs-btn cs-btn-secondary cs-btn-sm" id="pg-prev"' + (pState.page <= 1 ? ' disabled' : '') + '>Previous</button>' +
      '<button type="button" class="cs-btn cs-btn-secondary cs-btn-sm" id="pg-next"' + (pState.page >= pState.totalPages ? ' disabled' : '') + '>Next</button>' +
      '</div>' +
      '</div>';
    var prev = hostEl.querySelector("#pg-prev");
    var next = hostEl.querySelector("#pg-next");
    if (prev) prev.onclick = function () { onChange(pState.page - 1); };
    if (next) next.onclick = function () { onChange(pState.page + 1); };
  }

  function renderSkeletonTable() {
    return '<div class="cs-card" style="padding:16px;"><div class="cs-skeleton" style="width:45%;margin-bottom:12px;"></div>' +
      '<div class="cs-skeleton" style="margin-bottom:10px;"></div>' +
      '<div class="cs-skeleton" style="margin-bottom:10px;"></div>' +
      '<div class="cs-skeleton" style="width:75%;"></div></div>';
  }

  function renderSkeletonCards(count) {
    var html = [];
    for (var i = 0; i < count; i++) {
      html.push('<div class="cs-skeleton cs-skeleton-card"></div>');
    }
    return html.join("");
  }

  /* ---------------- Hash Navigation & Role Tabs ---------------- */
  function getTabsForRole(role) {
    if (role === "HOD" || role === "Admin") {
      return [
        { id: "profile", label: "My Profile", shortLabel: "Profile", icon: "profile", title: "HOD Profile & History", sub: "Account details for " + state.user.name },
        { id: "book", label: "Book Room", shortLabel: "Book", icon: "book", title: "Book a Campus Space", sub: "Step-by-step reservation for classrooms, labs, and seminar hall" },
        { id: "availability", label: "Explore & Availability", shortLabel: "Explore", icon: "availability", title: "Explore Rooms & Availability", sub: "Browse rooms and check live timetable or event conflicts" },
        { id: "requests", label: "Approvals & Bookings", shortLabel: "Approvals", icon: "requests", title: "Pending Approvals & Booked Rooms", sub: "Review student requests and manage active campus bookings" }
      ];
    }
    if (role === "Faculty") {
      return [
        { id: "profile", label: "My Profile", shortLabel: "Profile", icon: "profile", title: "Faculty Profile & History", sub: "Account details and 1-month booking history for " + state.user.name },
        { id: "book", label: "Book Room", shortLabel: "Book", icon: "book", title: "Book a Campus Space", sub: "Instant booking up to 5 days ahead (SR 1 up to 1 month)" },
        { id: "availability", label: "Explore & Availability", shortLabel: "Explore", icon: "availability", title: "Explore Rooms & Availability", sub: "Check timetable and event conflicts before reserving" },
        { id: "mybookings", label: "My Bookings", shortLabel: "Bookings", icon: "bookings", title: "My Bookings", sub: "Today's accepted, pending, and cancelled bookings" },
        { id: "cancel", label: "Manage Bookings", shortLabel: "Manage", icon: "cancel", title: "Manage Room Bookings", sub: "Search and cancel custom bookings (timetable slots protected)" },
        { id: "courses", label: "My Courses", shortLabel: "Courses", icon: "courses", title: "Teaching Courses", sub: "Courses assigned to " + state.user.name }
      ];
    }
    return [
      { id: "profile", label: "My Profile", shortLabel: "Profile", icon: "profile", title: "Student Profile & History", sub: "Account details and 1-month history for " + state.user.name },
      { id: "book", label: "Request Room", shortLabel: "Request", icon: "book", title: "Send Booking Request", sub: "Step-by-step classroom/lab request up to 3 days ahead (SR 1 1 month)" },
      { id: "availability", label: "Explore & Availability", shortLabel: "Explore", icon: "availability", title: "Explore Rooms & Availability", sub: "Browse rooms and check live timetable or event conflicts" },
      { id: "mybookings", label: "My Bookings", shortLabel: "Bookings", icon: "bookings", title: "My Bookings", sub: "Today's accepted, pending, and cancelled bookings" },
      { id: "courses", label: "My Courses", shortLabel: "Courses", icon: "courses", title: "Registered Courses", sub: "Enrolled courses and weekly timetable" },
      { id: "search", label: "Search Courses", shortLabel: "Search", icon: "search", title: "Course Directory", sub: "Browse courses by keyword and register for electives" },
      { id: "events", label: "Campus Events", shortLabel: "Events", icon: "events", title: "Upcoming Campus Events", sub: "Approved special events and room reservations" }
    ];
  }

  /* ---------------- Public Header & Footer Shell ---------------- */
  function renderPublicShell(activeNav, title, mainHtml) {
    document.title = title;
    var hasUser = !!state.user;

    appEl.innerHTML =
      '<div class="cs-public-shell">' +
      '<header class="cs-header">' +
      '<div class="cs-container cs-header-inner">' +
      '<a href="#home" class="cs-brand" id="cs-brand-home">' +
      '<span class="cs-brand-icon" aria-hidden="true">' + ICONS.gradCap + '</span>' +
      '<span class="cs-brand-text">' +
      '<strong>CampusSlot</strong>' +
      '<span>Smart Campus</span>' +
      '</span>' +
      '</a>' +

      '<nav class="cs-nav" aria-label="Primary Navigation">' +
      '<a href="#home" class="cs-nav-link ' + (activeNav === "home" ? "active" : "") + '" id="cs-nav-home">Home</a>' +
      '<a href="#explore-rooms" class="cs-nav-link ' + (activeNav === "explore" || activeNav === "room-detail" ? "active" : "") + '" id="cs-nav-explore">Explore Rooms</a>' +
      '<a href="#my-bookings" class="cs-nav-link ' + (activeNav === "bookings" ? "active" : "") + '" id="cs-nav-bookings">My Bookings</a>' +
      '<a href="#how-it-works" class="cs-nav-link ' + (activeNav === "how" ? "active" : "") + '" id="cs-nav-how">How It Works</a>' +
      '</nav>' +

      '<div class="cs-header-right">' +
      '<button type="button" class="theme-toggle-btn" id="theme-toggle-btn" role="switch" aria-checked="' + (getStoredTheme() === "dark" ? "true" : "false") + '" aria-label="Toggle Obsidian Dark and Light Crimson theme" title="' + (getStoredTheme() === "dark" ? "Switch to Light Crimson theme" : "Switch to Obsidian Black & Crimson theme") + '">' +
      themeToggleInnerHtml(getStoredTheme() === "dark") +
      '</button>' +
      '<button type="button" class="cs-btn cs-btn-secondary" id="btn-go-login">' + (hasUser ? "Dashboard" : "Sign In") + '</button>' +
      '<button type="button" class="cs-btn cs-btn-primary" id="btn-go-signup">' + (hasUser ? "Sign Out" : "Get Started") + '</button>' +
      '<button type="button" class="cs-menu-btn" id="cs-menu-toggle" aria-expanded="false" aria-controls="cs-mobile-drawer" aria-label="Toggle navigation menu">' +
      ICONS.menu +
      '</button>' +
      '</div>' +
      '</div>' +

      '<div class="cs-mobile-drawer" id="cs-mobile-drawer" hidden>' +
      '<nav class="cs-mobile-links" aria-label="Mobile Navigation">' +
      '<a href="#home" class="cs-mobile-link ' + (activeNav === "home" ? "active" : "") + '" id="cs-mob-home">Home</a>' +
      '<a href="#explore-rooms" class="cs-mobile-link ' + (activeNav === "explore" || activeNav === "room-detail" ? "active" : "") + '" id="cs-mob-explore">Explore Rooms</a>' +
      '<a href="#my-bookings" class="cs-mobile-link ' + (activeNav === "bookings" ? "active" : "") + '" id="cs-mob-bookings">My Bookings</a>' +
      '<a href="#how-it-works" class="cs-mobile-link ' + (activeNav === "how" ? "active" : "") + '" id="cs-mob-how">How It Works</a>' +
      '</nav>' +
      '<div class="cs-mobile-auth">' +
      '<button type="button" class="cs-btn cs-btn-secondary cs-btn-block" id="cs-mob-login">' + (hasUser ? "Dashboard" : "Sign In") + '</button>' +
      '<button type="button" class="cs-btn cs-btn-primary cs-btn-block" id="cs-mob-signup">' + (hasUser ? "Sign Out" : "Get Started") + '</button>' +
      '</div>' +
      '</div>' +
      '</header>' +

      '<main class="cs-public-main" id="main-content">' + mainHtml + '</main>' +

      '<footer class="cs-footer">' +
      '<div class="cs-container cs-footer-inner">' +
      '<div class="cs-footer-grid">' +
      '<div class="cs-footer-brand">' +
      '<div class="cs-brand">' +
      '<span class="cs-brand-icon" aria-hidden="true">' + ICONS.gradCap + '</span>' +
      '<span class="cs-brand-text"><strong>CampusSlot</strong><span>Smart Campus</span></span>' +
      '</div>' +
      '<p>A unified Classroom &amp; Lab Booking System helping students, faculty, and department heads schedule academic spaces cleanly without clashes.</p>' +
      '</div>' +

      '<div class="cs-footer-col">' +
      '<h3>Quick Links</h3>' +
      '<ul>' +
      '<li><a href="#home" id="cs-foot-home">Home</a></li>' +
      '<li><a href="#explore-rooms" id="cs-foot-explore">Explore Rooms</a></li>' +
      '<li><a href="#my-bookings" id="cs-foot-bookings">My Bookings</a></li>' +
      '<li><a href="#how-it-works" id="cs-foot-how">How It Works</a></li>' +
      '</ul>' +
      '</div>' +

      '<div class="cs-footer-col">' +
      '<h3>Services</h3>' +
      '<ul>' +
      '<li><a href="#explore-rooms" id="cs-foot-srv1">Classroom Booking</a></li>' +
      '<li><a href="#explore-rooms" id="cs-foot-srv2">Laboratory Booking</a></li>' +
      '<li><a href="#my-bookings" id="cs-foot-srv3">Booking Management</a></li>' +
      '</ul>' +
      '</div>' +

      '<div class="cs-footer-col">' +
      '<h3>Contact Information</h3>' +
      '<ul class="cs-footer-contact">' +
      '<li>Academic &amp; CSE Block, Campus Center</li>' +
      '<li>Email: support@campusslot.edu</li>' +
      '<li>Phone: +91 (000) 000-0000</li>' +
      '<li>Hours: Mon–Sat, 9:00 AM – 5:30 PM</li>' +
      '</ul>' +
      '</div>' +
      '</div>' +

      '<div class="cs-footer-bottom">' +
      '<p>&copy; 2026 CampusSlot. All Rights Reserved.</p>' +
      '<p>Smart Campus – Classroom &amp; Lab Booking System</p>' +
      '</div>' +
      '</div>' +
      '</footer>' +
      '</div>';

    var drawer = document.getElementById("cs-mobile-drawer");
    var menuToggle = document.getElementById("cs-menu-toggle");
    function setMobileMenu(open) {
      if (!drawer || !menuToggle) return;
      drawer.hidden = !open;
      menuToggle.setAttribute("aria-expanded", open ? "true" : "false");
      menuToggle.innerHTML = open ? ICONS.close : ICONS.menu;
    }
    if (menuToggle) {
      menuToggle.onclick = function () { setMobileMenu(drawer.hidden); };
    }

    function topLeftClick() {
      setMobileMenu(false);
      if (state.user) renderDashboard();
      else renderLogin();
    }
    function topRightClick() {
      setMobileMenu(false);
      if (state.user) openLogoutModal();
      else renderSignup();
    }
    function goHome(e) { if (e) e.preventDefault(); setMobileMenu(false); navigateHash("home"); renderLanding(); }
    function goExplore(e) { if (e) e.preventDefault(); setMobileMenu(false); navigateHash("explore-rooms"); renderExploreRoomsPage(); }
    function goBookings(e) { if (e) e.preventDefault(); setMobileMenu(false); navigateHash("my-bookings"); renderMyBookingsPage(); }
    function goHow(e) { if (e) e.preventDefault(); setMobileMenu(false); navigateHash("how-it-works"); renderHowItWorksPage(); }

    document.getElementById("btn-go-login").onclick = topLeftClick;
    document.getElementById("btn-go-signup").onclick = topRightClick;
    document.getElementById("cs-mob-login").onclick = topLeftClick;
    document.getElementById("cs-mob-signup").onclick = topRightClick;
    var pubThemeBtn = document.getElementById("theme-toggle-btn");
    if (pubThemeBtn) {
      pubThemeBtn.onclick = function () {
        applyTheme(getStoredTheme() === "dark" ? "light" : "dark");
      };
    }

    document.getElementById("cs-brand-home").onclick = goHome;
    document.getElementById("cs-nav-home").onclick = goHome;
    document.getElementById("cs-mob-home").onclick = goHome;
    document.getElementById("cs-foot-home").onclick = goHome;

    document.getElementById("cs-nav-explore").onclick = goExplore;
    document.getElementById("cs-mob-explore").onclick = goExplore;
    document.getElementById("cs-foot-explore").onclick = goExplore;
    document.getElementById("cs-foot-srv1").onclick = goExplore;
    document.getElementById("cs-foot-srv2").onclick = goExplore;

    document.getElementById("cs-nav-bookings").onclick = goBookings;
    document.getElementById("cs-mob-bookings").onclick = goBookings;
    document.getElementById("cs-foot-bookings").onclick = goBookings;
    document.getElementById("cs-foot-srv3").onclick = goBookings;

    document.getElementById("cs-nav-how").onclick = goHow;
    document.getElementById("cs-mob-how").onclick = goHow;
    document.getElementById("cs-foot-how").onclick = goHow;
  }

  var lastRoutedHash = window.location.hash || "";

  function navigateHash(hash, useReplace) {
    try {
      var target = "#" + hash;
      lastRoutedHash = target;
      if (window.location.hash !== target) {
        if (useReplace && window.history.replaceState) {
          window.history.replaceState(null, "", target);
        } else if (window.history.pushState) {
          window.history.pushState(null, "", target);
        } else {
          window.location.hash = target;
        }
      }
    } catch (e) { }
  }

  /* ---------------- A. LANDING PAGE ---------------- */
  function renderLanding() {
    state.view = "landing";
    var rbc = getRoomsByCapacity();
    var allRooms = rbc.all || DEFAULT_ALL_ROOMS;
    var classCount = (rbc["Building 1 Smart Classrooms"] || []).length + (rbc["Building 2 Classrooms"] || []).length;
    var labCount = (rbc["Labs (LB 1 - LB 14)"] || []).length;
    var semCount = (rbc["Seminar Room (SR 1)"] || []).length;

    var faqs = [
      { q: "How far in advance can students and faculty book?", a: "Students can submit room requests up to 3 days in advance, Faculty can book directly up to 5 days in advance, and Seminar Hall (SR 1) can be booked up to 1 month ahead." },
      { q: "What are the campus booking operating hours?", a: "Bookings and room requests are permitted between 09:00 AM and 05:30 PM using 12-hour AM/PM scheduling." },
      { q: "How does approval and conflict checking work?", a: "CampusSlot checks live weekly course timetables and existing approved campus reservations before allowing a request. Faculty and HOD bookings confirm immediately; student requests go to HOD for approval." },
      { q: "Can timetable lecture slots be cancelled?", a: "Weekly timetable course slots are protected and cannot be cancelled through custom booking management. Only custom date-specific reservations can be cancelled." }
    ];

    var previewData = {
      classrooms: [
        { code: "LH 122", meta: "Building 1 · Smart Classroom · 9:00 AM – 5:30 PM", status: "Active Space" },
        { code: "LH 231", meta: "Building 2 · Lecture Hall · 9:00 AM – 5:30 PM", status: "Active Space" }
      ],
      labs: [
        { code: "LB 13", meta: "Computing Block · Computer Lab · 9:00 AM – 5:30 PM", status: "Active Space" },
        { code: "LB 04", meta: "Computing Block · Computer Lab · 9:00 AM – 5:30 PM", status: "Active Space" }
      ],
      seminar: [
        { code: "SR 1", meta: "Main Academic Block · 1 Month Advance", status: "Open Policy" }
      ]
    };

    var featuredCodes = ["SR 1", "LH 122", "LH 231", "LB 13"];

    var html =
      '<section class="cs-hero">' +
      '<div class="cs-container cs-hero-grid">' +
      '<div>' +
      '<span class="cs-badge cs-badge-info"><span class="cs-dot" aria-hidden="true"></span>Smart Campus Platform</span>' +
      '<h1 class="cs-hero-title">Your Campus. Your Space.<br><span class="cs-hero-accent">Book It Smartly.</span></h1>' +
      '<p class="cs-hero-sub">Discover available classrooms and laboratories, reserve your preferred time slots, and manage all your campus bookings in one place.</p>' +
      '<div class="cs-hero-ctas">' +
      '<button type="button" class="cs-btn cs-btn-primary cs-btn-lg" id="hero-explore-btn"><span>Explore Available Rooms</span>' + ICONS.arrowRight + '</button>' +
      '<button type="button" class="cs-btn cs-btn-secondary cs-btn-lg" id="hero-started-btn">' + (state.user ? "Go to Dashboard" : "Get Started") + '</button>' +
      '</div>' +
      '<div class="cs-hero-meta">' +
      '<span>' + esc(String(allRooms.length)) + ' Total Campus Spaces</span>' +
      '<span>12-Hour AM / PM Scheduling</span>' +
      '<span>HOD · Faculty · Students</span>' +
      '</div>' +
      '</div>' +

      '<div class="cs-hero-visual">' +
      '<div class="cs-campus-frame">' +
      '<img src="/images/BCET.png" alt="Academic and Computer Science Campus Building">' +
      '<span class="cs-campus-label">Academic &amp; Technology Campus</span>' +
      '</div>' +
      '<div class="cs-preview-card">' +
      '<div class="cs-preview-head">' +
      '<div><strong>Campus Space Directory Preview</strong><span>Select category to inspect spaces</span></div>' +
      '<span class="cs-badge cs-badge-success"><span class="cs-dot" aria-hidden="true"></span>9:00 AM – 5:30 PM</span>' +
      '</div>' +
      '<div class="cs-tab-pills" role="tablist">' +
      '<button type="button" class="cs-pill-btn active" data-pcat="classrooms">Classrooms</button>' +
      '<button type="button" class="cs-pill-btn" data-pcat="labs">Computer Labs</button>' +
      '<button type="button" class="cs-pill-btn" data-pcat="seminar">Seminar Hall</button>' +
      '</div>' +
      '<div class="cs-preview-list" id="hero-preview-list"></div>' +
      '</div>' +
      '</div>' +
      '</div>' +
      '</section>' +

      '<section class="cs-band">' +
      '<div class="cs-container">' +
      '<div class="cs-stats-grid">' +
      '<div class="cs-stat-card"><span>Total Spaces</span><strong>' + esc(String(allRooms.length)) + '</strong><small>Configured campus rooms &amp; labs</small></div>' +
      '<div class="cs-stat-card"><span>Classrooms</span><strong>' + esc(String(classCount)) + '</strong><small>Building 1 &amp; Building 2 halls</small></div>' +
      '<div class="cs-stat-card"><span>Computer Labs</span><strong>' + esc(String(labCount)) + '</strong><small>LB 1 – LB 14 computing centers</small></div>' +
      '<div class="cs-stat-card"><span>Seminar Halls</span><strong>' + esc(String(semCount)) + '</strong><small>SR 1 · Bookable 1 month ahead</small></div>' +
      '</div>' +
      '</div>' +
      '</section>' +

      '<section class="cs-band cs-band-white">' +
      '<div class="cs-container">' +
      '<div class="cs-band-head">' +
      '<div>' +
      '<span class="cs-band-kicker">Featured Campus Spaces</span>' +
      '<h2 class="cs-band-title">Explore Classrooms, Labs &amp; Seminar Halls</h2>' +
      '<p class="cs-band-sub">Click any space to view facilities, booking advance limits, and slot availability schedules.</p>' +
      '</div>' +
      '<button type="button" class="cs-btn cs-btn-secondary" id="band-all-rooms">View All ' + esc(String(allRooms.length)) + ' Spaces &rarr;</button>' +
      '</div>' +
      '<div class="cs-grid-4">' +
      featuredCodes.map(function (code) {
        var m = roomMetaFor(code);
        return '<article class="cs-card cs-room-card">' +
          '<div class="cs-room-card-top">' +
          '<div class="cs-icon-box" aria-hidden="true">' + ICONS[m.icon] + '</div>' +
          '<span class="cs-badge cs-badge-info">' + esc(m.building) + '</span>' +
          '</div>' +
          '<div>' +
          '<h3>' + esc(m.code) + '</h3>' +
          '<p>' + esc(m.type) + ' · ' + esc(m.advance) + '</p>' +
          '</div>' +
          '<div class="cs-room-actions">' +
          '<button type="button" class="cs-btn cs-btn-secondary cs-btn-sm cs-btn-block" data-view-room="' + esc(m.code) + '">View Details</button>' +
          '</div>' +
          '</article>';
      }).join("") +
      '</div>' +
      '</div>' +
      '</section>' +

      '<section class="cs-band">' +
      '<div class="cs-container">' +
      '<div class="cs-band-head">' +
      '<div>' +
      '<span class="cs-band-kicker">Booking Workflow</span>' +
      '<h2 class="cs-band-title">How CampusSlot Works</h2>' +
      '<p class="cs-band-sub">A structured, clash-free process built around real academic schedules.</p>' +
      '</div>' +
      '<button type="button" class="cs-btn cs-btn-ghost" id="band-how-detail">Full Workflow Guide &rarr;</button>' +
      '</div>' +
      '<div class="cs-grid-4">' +
      '<div class="cs-card"><span class="cs-step-num">01</span><h3>Find a Space</h3><p>Filter Lecture Halls, Labs (LB 1–14), or Seminar Hall (SR 1) by building or room code.</p></div>' +
      '<div class="cs-card"><span class="cs-step-num">02</span><h3>Check Conflicts</h3><p>Verify against live course timetables and approved campus reservations between 9:00 AM and 5:30 PM.</p></div>' +
      '<div class="cs-card"><span class="cs-step-num">03</span><h3>Reserve or Request</h3><p>Faculty &amp; HOD confirm immediately; students submit requests for transparent HOD review.</p></div>' +
      '<div class="cs-card"><span class="cs-step-num">04</span><h3>Manage Bookings</h3><p>Track Accepted, Pending, and Cancelled statuses for today and across the past 1 month.</p></div>' +
      '</div>' +
      '</div>' +
      '</section>' +

      '<section class="cs-band cs-band-white">' +
      '<div class="cs-container">' +
      '<div class="cs-band-head">' +
      '<div>' +
      '<span class="cs-band-kicker">Campus Facilities</span>' +
      '<h2 class="cs-band-title">Built for Every Academic Department</h2>' +
      '</div>' +
      '</div>' +
      '<div class="cs-grid-3">' +
      '<div class="cs-card"><div class="cs-icon-box" aria-hidden="true">' + ICONS.chalkboard + '</div><h3>Smart &amp; Lecture Classrooms</h3><p>Equipped lecture halls across Building 1 (LH 111–133) and Building 2 (LH 231–236) for classes and reviews.</p></div>' +
      '<div class="cs-card"><div class="cs-icon-box" aria-hidden="true">' + ICONS.monitor + '</div><h3>Computing Laboratories</h3><p>Fourteen dedicated labs (LB 1–14) supporting technical practicals, coding sessions, and workshops.</p></div>' +
      '<div class="cs-card"><div class="cs-icon-box" aria-hidden="true">' + ICONS.shield + '</div><h3>Role-Safe Scheduling</h3><p>Weekly timetable classes stay protected while HOD, Faculty, and Student advance limits are enforced automatically.</p></div>' +
      '</div>' +
      '</div>' +
      '</section>' +

      '<section class="cs-band">' +
      '<div class="cs-container">' +
      '<div class="cs-band-head">' +
      '<div>' +
      '<span class="cs-band-kicker">Frequently Asked Questions</span>' +
      '<h2 class="cs-band-title">Booking Rules &amp; Platform Policies</h2>' +
      '</div>' +
      '</div>' +
      '<div class="cs-faq-list">' +
      faqs.map(function (f, i) {
        return '<div class="cs-faq-item">' +
          '<button type="button" class="cs-faq-btn" aria-expanded="' + (i === 0 ? "true" : "false") + '" data-faq="' + i + '">' +
          '<span>' + esc(f.q) + '</span><span>' + (i === 0 ? "−" : "+") + '</span>' +
          '</button>' +
          '<div class="cs-faq-body" id="faq-body-' + i + '"' + (i === 0 ? "" : " hidden") + '>' + esc(f.a) + '</div>' +
          '</div>';
      }).join("") +
      '</div>' +
      '</div>' +
      '</section>';

    renderPublicShell("home", "CampusSlot — Smart Campus Classroom & Lab Booking System", html);

    var pHost = document.getElementById("hero-preview-list");
    function drawHeroPreview(cat) {
      var list = previewData[cat] || previewData.classrooms;
      pHost.innerHTML = list.map(function (item) {
        return '<div class="cs-preview-row">' +
          '<div><strong>' + esc(item.code) + '</strong><span>' + esc(item.meta) + '</span></div>' +
          '<button type="button" class="cs-badge cs-badge-success" style="border:none;cursor:pointer;" data-view-room="' + esc(item.code) + '">' + esc(item.status) + ' &rarr;</button>' +
          '</div>';
      }).join("");
      pHost.querySelectorAll("[data-view-room]").forEach(function (b) {
        b.onclick = function () {
          var code = b.getAttribute("data-view-room");
          navigateHash("room-" + encodeURIComponent(code));
          renderRoomDetailsPage(code);
        };
      });
    }
    drawHeroPreview("classrooms");

    appEl.querySelectorAll("[data-pcat]").forEach(function (btn) {
      btn.onclick = function () {
        appEl.querySelectorAll("[data-pcat]").forEach(function (b) { b.classList.remove("active"); });
        btn.classList.add("active");
        drawHeroPreview(btn.getAttribute("data-pcat"));
      };
    });

    appEl.querySelectorAll("[data-view-room]").forEach(function (btn) {
      btn.onclick = function () {
        var code = btn.getAttribute("data-view-room");
        navigateHash("room-" + encodeURIComponent(code));
        renderRoomDetailsPage(code);
      };
    });

    appEl.querySelectorAll("[data-faq]").forEach(function (btn) {
      btn.onclick = function () {
        var idx = btn.getAttribute("data-faq");
        var body = document.getElementById("faq-body-" + idx);
        var open = !body.hidden;
        body.hidden = open;
        btn.setAttribute("aria-expanded", open ? "false" : "true");
        btn.lastChild.textContent = open ? "+" : "−";
      };
    });

    document.getElementById("hero-explore-btn").onclick = function () { navigateHash("explore-rooms"); renderExploreRoomsPage(); };
    document.getElementById("band-all-rooms").onclick = function () { navigateHash("explore-rooms"); renderExploreRoomsPage(); };
    document.getElementById("band-how-detail").onclick = function () { navigateHash("how-it-works"); renderHowItWorksPage(); };
    document.getElementById("hero-started-btn").onclick = function () {
      if (state.user) renderDashboard();
      else renderSignup();
    };
    window.scrollTo({ top: 0, behavior: "auto" });
  }

  /* ---------------- B. EXPLORE ROOMS PAGE ---------------- */
  function renderExploreRoomsPage() {
    var capFilters = (state.meta && state.meta.capacityFilters) || DEFAULT_CAP_FILTERS;
    var roomsByCap = getRoomsByCapacity();

    var html =
      '<section class="cs-page">' +
      '<div class="cs-container">' +
      '<div class="cs-page-head">' +
      '<div>' +
      '<span class="cs-badge cs-badge-info">Room &amp; Lab Discovery</span>' +
      '<h1>Explore Campus Rooms</h1>' +
      '<p>Search classrooms, computing labs, and the seminar hall. Filter by building or advance booking policy.</p>' +
      '</div>' +
      '<div class="cs-view-switch" role="group" aria-label="Layout view">' +
      '<button type="button" class="active" id="ex-view-grid" aria-pressed="true">Grid</button>' +
      '<button type="button" id="ex-view-list" aria-pressed="false">List</button>' +
      '</div>' +
      '</div>' +

      '<div class="cs-toolbar">' +
      '<div class="cs-toolbar-controls">' +
      '<input class="cs-input" id="ex-search" type="search" placeholder="Search room code or building (e.g., LH 122, LB 13, SR 1)…" style="flex:1 1 220px;">' +
      '<select class="cs-select" id="ex-cat" aria-label="Building or category" style="flex:0 1 220px;">' +
      capFilters.map(function (c) { return '<option value="' + esc(c) + '">' + esc(c) + '</option>'; }).join("") +
      '</select>' +
      '<select class="cs-select" id="ex-policy" aria-label="Booking advance policy" style="flex:0 1 190px;">' +
      '<option value="all">All Booking Windows</option>' +
      '<option value="1month">1 Month Advance (SR 1)</option>' +
      '<option value="standard">3d Student / 5d Faculty</option>' +
      '</select>' +
      '</div>' +
      '<div class="cs-toolbar-right">' +
      '<button type="button" class="cs-btn cs-btn-secondary cs-btn-sm" id="ex-reset">Reset Filters</button>' +
      '</div>' +
      '</div>' +

      '<div class="cs-grid-3" id="ex-results">' + renderSkeletonCards(6) + '</div>' +
      '<div id="ex-pagination"></div>' +
      '</div>' +
      '</section>';

    renderPublicShell("explore", "CampusSlot — Explore Rooms", html);
    window.scrollTo({ top: 0, behavior: "auto" });

    var searchEl = document.getElementById("ex-search");
    var catEl = document.getElementById("ex-cat");
    var policyEl = document.getElementById("ex-policy");
    var resultsEl = document.getElementById("ex-results");
    var pageEl = document.getElementById("ex-pagination");
    var btnGrid = document.getElementById("ex-view-grid");
    var btnList = document.getElementById("ex-view-list");

    var viewMode = "grid";
    var curPage = 1;

    function applyFilterAndDraw() {
      var key = catEl.value === "All Rooms" ? "all" : catEl.value;
      var base = roomsByCap[key] || roomsByCap.all || [];
      var q = searchEl.value.trim().toLowerCase();
      var pol = policyEl.value;

      var filtered = base.filter(function (code) {
        var m = roomMetaFor(code);
        if (pol !== "all" && m.advanceKey !== pol) return false;
        if (!q) return true;
        return m.code.toLowerCase().indexOf(q) !== -1 ||
          m.type.toLowerCase().indexOf(q) !== -1 ||
          m.building.toLowerCase().indexOf(q) !== -1;
      });

      resultsEl.className = viewMode === "list" ? "cs-rooms-list" : "cs-grid-3";
      if (!filtered.length) {
        resultsEl.innerHTML = '<div class="empty-state col-span-full">No campus spaces match the selected filters. Try clearing your search or selecting All Rooms.</div>';
        pageEl.innerHTML = "";
        return;
      }

      var pState = paginateList(filtered, curPage, 9);
      curPage = pState.page;

      resultsEl.innerHTML = pState.items.map(function (code) {
        var m = roomMetaFor(code);
        return '<article class="cs-card cs-room-card">' +
          '<div style="flex:1 1 220px;">' +
          '<div class="cs-room-card-top">' +
          '<span class="cs-badge cs-badge-info">' + esc(m.building) + '</span>' +
          '<span class="cs-badge cs-badge-success"><span class="cs-dot" aria-hidden="true"></span>9:00 AM – 5:30 PM</span>' +
          '</div>' +
          '<h3 style="margin:8px 0 4px;">' + esc(m.code) + ' — ' + esc(m.type) + '</h3>' +
          '<p style="margin-bottom:10px;">' + esc(m.advance) + '</p>' +
          '<div class="cs-room-specs">' +
          m.facilities.slice(0, 3).map(function (f) { return '<span class="cs-spec-chip">' + esc(f) + '</span>'; }).join("") +
          '</div>' +
          '</div>' +
          '<div class="cs-room-actions">' +
          '<button type="button" class="cs-btn cs-btn-secondary cs-btn-sm" data-rd="' + esc(m.code) + '">View Details</button>' +
          '<button type="button" class="cs-btn cs-btn-primary cs-btn-sm" data-bk="' + esc(m.code) + '">' + (state.user ? "Book Now" : "Check Slots") + '</button>' +
          '</div>' +
          '</article>';
      }).join("");

      resultsEl.querySelectorAll("[data-rd]").forEach(function (b) {
        b.onclick = function () {
          var code = b.getAttribute("data-rd");
          navigateHash("room-" + encodeURIComponent(code));
          renderRoomDetailsPage(code);
        };
      });
      resultsEl.querySelectorAll("[data-bk]").forEach(function (b) {
        b.onclick = function () {
          var code = b.getAttribute("data-bk");
          if (state.user) {
            state.bookingDraft.room = code;
            state.bookingDraft.capFilter = roomMetaFor(code).category;
            state.activeTab = "book";
            state.tabHistory = [];
            renderDashboard();
          } else {
            navigateHash("room-" + encodeURIComponent(code));
            renderRoomDetailsPage(code);
          }
        };
      });

      renderPaginationBar(pageEl, pState, function (nextPg) {
        curPage = nextPg;
        applyFilterAndDraw();
      });
    }

    searchEl.oninput = function () { curPage = 1; applyFilterAndDraw(); };
    catEl.onchange = function () { curPage = 1; applyFilterAndDraw(); };
    policyEl.onchange = function () { curPage = 1; applyFilterAndDraw(); };
    document.getElementById("ex-reset").onclick = function () {
      searchEl.value = "";
      catEl.value = "All Rooms";
      policyEl.value = "all";
      curPage = 1;
      applyFilterAndDraw();
    };

    btnGrid.onclick = function () {
      viewMode = "grid";
      btnGrid.classList.add("active"); btnGrid.setAttribute("aria-pressed", "true");
      btnList.classList.remove("active"); btnList.setAttribute("aria-pressed", "false");
      applyFilterAndDraw();
    };
    btnList.onclick = function () {
      viewMode = "list";
      btnList.classList.add("active"); btnList.setAttribute("aria-pressed", "true");
      btnGrid.classList.remove("active"); btnGrid.setAttribute("aria-pressed", "false");
      applyFilterAndDraw();
    };

    setTimeout(applyFilterAndDraw, 120);
  }

  /* ---------------- C. ROOM DETAILS PAGE ---------------- */
  function renderRoomDetailsPage(roomCode) {
    var m = roomMetaFor(roomCode || "LH 122");
    state.selectedRoomCode = m.code;

    var galleryImages = [
      { src: "/images/BCET.png", alt: m.code + " — Academic Campus Building" },
      { src: "/images/img.jpg", alt: m.code + " — Campus Facility Surroundings" }
    ];

    var html =
      '<section class="cs-page">' +
      '<div class="cs-container">' +
      '<div style="margin-bottom:16px;">' +
      '<button type="button" class="cs-btn cs-btn-secondary cs-btn-sm" id="rd-back">&larr; Back to Explore Rooms</button>' +
      '</div>' +

      '<div class="cs-detail-grid">' +
      '<div class="cs-detail-gallery">' +
      '<div class="cs-detail-main-img"><img id="rd-hero-img" src="' + galleryImages[0].src + '" alt="' + esc(galleryImages[0].alt) + '"></div>' +
      '<div class="cs-detail-thumbs">' +
      galleryImages.map(function (im, i) {
        return '<button type="button" class="cs-detail-thumb ' + (i === 0 ? "active" : "") + '" data-gidx="' + i + '"><img src="' + im.src + '" alt="' + esc(im.alt) + '"></button>';
      }).join("") +
      '</div>' +
      '<div class="cs-card">' +
      '<div class="cs-room-card-top" style="margin-bottom:8px;">' +
      '<span class="cs-badge cs-badge-info">' + esc(m.category) + '</span>' +
      '<span class="cs-badge cs-badge-success"><span class="cs-dot" aria-hidden="true"></span>' + esc(m.advance) + '</span>' +
      '</div>' +
      '<h1 style="margin:6px 0;font-size:24px;color:var(--navy);">' + esc(m.code) + ' — ' + esc(m.type) + '</h1>' +
      '<p style="margin-bottom:14px;">' + esc(m.description) + '</p>' +
      '<div class="kv-row"><div class="kv-key">Building / Location</div><div class="kv-val">' + esc(m.building + " · " + m.floor) + '</div></div>' +
      '<div class="kv-row"><div class="kv-key">Booking Hours</div><div class="kv-val">09:00 AM – 05:30 PM (12-hr AM/PM)</div></div>' +
      '<div class="kv-row"><div class="kv-key">Facilities</div><div class="kv-val">' +
      m.facilities.map(function (f) { return '<span class="cs-spec-chip">' + esc(f) + '</span>'; }).join("") +
      '</div></div>' +
      '</div>' +
      '</div>' +

      '<div class="cs-card">' +
      '<h2 style="margin:0 0 6px;font-size:19px;color:var(--navy);">Check Availability &amp; Schedule Slot</h2>' +
      '<p style="margin:0 0 16px;">Choose a date and a preset campus slot or custom 12-hour window.</p>' +

      '<div class="cs-field" style="margin-bottom:14px;">' +
      '<label for="rd-date">Select Date</label>' +
      '<input class="cs-input" id="rd-date" type="date" min="' + esc(todayIso()) + '" value="' + esc(todayIso()) + '">' +
      '<div class="rd-cal-box" id="rd-calendar" aria-label="Monthly availability calendar"></div>' +
      '</div>' +

      '<div class="cs-field" style="margin-bottom:14px;">' +
      '<label>Standard Time Slots</label>' +
      '<div class="cs-slot-grid" id="rd-presets">' +
      PRESET_SLOTS.map(function (s, idx) {
        return '<button type="button" class="cs-slot-chip ' + (idx === 0 ? "active" : "") + '" data-pidx="' + idx + '">' +
          '<strong>' + esc(s.label) + '</strong>' +
          '<span>Click to select window</span>' +
          '</button>';
      }).join("") +
      '</div>' +
      '</div>' +

      '<div class="cs-form-grid-2" style="margin-bottom:14px;">' +
      '<div class="cs-field">' +
      '<label for="rd-start">Start Time (12-hr)</label>' +
      '<div class="time-12h-group">' +
      '<input class="cs-input" id="rd-start" type="text" inputmode="text" maxlength="5" value="09:00">' +
      '<select class="cs-select" id="rd-start-ampm"><option value="AM">AM</option><option value="PM">PM</option></select>' +
      '</div>' +
      '</div>' +
      '<div class="cs-field">' +
      '<label for="rd-end">End Time (12-hr)</label>' +
      '<div class="time-12h-group">' +
      '<input class="cs-input" id="rd-end" type="text" inputmode="text" maxlength="5" value="10:30">' +
      '<select class="cs-select" id="rd-end-ampm"><option value="AM">AM</option><option value="PM">PM</option></select>' +
      '</div>' +
      '</div>' +
      '</div>' +

      '<div id="rd-status" class="status-banner" style="margin-bottom:14px;" hidden></div>' +

      '<div style="display:flex;flex-wrap:wrap;gap:10px;">' +
      '<button type="button" class="cs-btn cs-btn-secondary" id="rd-check-btn" style="flex:1 1 160px;">Check Slot Conflict</button>' +
      '<button type="button" class="cs-btn cs-btn-primary" id="rd-book-btn" style="flex:1 1 160px;">' + (state.user ? "Continue to Booking &rarr;" : "Sign In to Book &rarr;") + '</button>' +
      '</div>' +
      '</div>' +
      '</div>' +
      '</div>' +
      '</section>';

    renderPublicShell("room-detail", "CampusSlot — " + m.code, html);
    window.scrollTo({ top: 0, behavior: "auto" });

    document.getElementById("rd-back").onclick = function () {
      navigateHash("explore-rooms");
      renderExploreRoomsPage();
    };

    appEl.querySelectorAll("[data-gidx]").forEach(function (thumb) {
      thumb.onclick = function () {
        var idx = Number(thumb.getAttribute("data-gidx"));
        appEl.querySelectorAll("[data-gidx]").forEach(function (t) { t.classList.remove("active"); });
        thumb.classList.add("active");
        var hero = document.getElementById("rd-hero-img");
        hero.src = galleryImages[idx].src;
        hero.alt = galleryImages[idx].alt;
      };
    });

    var startEl = document.getElementById("rd-start");
    var startAp = document.getElementById("rd-start-ampm");
    var endEl = document.getElementById("rd-end");
    var endAp = document.getElementById("rd-end-ampm");
    var dateEl = document.getElementById("rd-date");
    var calHost = document.getElementById("rd-calendar");
    var statusEl = document.getElementById("rd-status");
    bindTimeColonFilter(startEl);
    bindTimeColonFilter(endEl);

    function toIsoDate(y, mIdx, dNum) {
      return y + "-" + String(mIdx + 1).padStart(2, "0") + "-" + String(dNum).padStart(2, "0");
    }

    var todayStr = todayIso();
    var initParts = (dateEl.value || todayStr).split("-");
    var calYear = Number(initParts[0]) || new Date().getFullYear();
    var calMonth = (Number(initParts[1]) || (new Date().getMonth() + 1)) - 1;

    function drawInlineCalendar() {
      if (!calHost) return;
      var selectedStr = dateEl.value || todayStr;
      var monthName = new Date(calYear, calMonth, 1).toLocaleDateString(undefined, { month: "long", year: "numeric" });
      var firstDow = new Date(calYear, calMonth, 1).getDay();
      var daysInMonth = new Date(calYear, calMonth + 1, 0).getDate();
      var dows = ["Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"];
      var cells = dows.map(function (d) { return '<div class="cal-dow">' + d + '</div>'; });
      for (var blank = 0; blank < firstDow; blank++) {
        cells.push('<div class="cal-cell" aria-hidden="true"></div>');
      }
      for (var day = 1; day <= daysInMonth; day++) {
        var iso = toIsoDate(calYear, calMonth, day);
        var isPast = iso < todayStr;
        var cls = "cal-cell";
        if (!isPast) cls += " cal-cell-btn";
        if (isPast) cls += " cal-muted";
        if (iso === todayStr) cls += " cal-today";
        if (iso === selectedStr) cls += " cal-selected";
        cells.push(
          '<button type="button" class="' + cls + '" data-cal-iso="' + iso + '"' + (isPast ? " disabled" : "") + '>' + day + '</button>'
        );
      }
      calHost.innerHTML =
        '<div class="cal-header">' +
        '<div class="cal-month-title">' + esc(monthName) + '</div>' +
        '<div class="cal-nav">' +
        '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="rd-cal-prev" aria-label="Previous month">&lsaquo;</button>' +
        '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="rd-cal-today">Today</button>' +
        '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="rd-cal-next" aria-label="Next month">&rsaquo;</button>' +
        '</div>' +
        '</div>' +
        '<div class="cal-grid">' + cells.join("") + '</div>';

      document.getElementById("rd-cal-prev").onclick = function () {
        calMonth--;
        if (calMonth < 0) { calMonth = 11; calYear--; }
        drawInlineCalendar();
      };
      document.getElementById("rd-cal-next").onclick = function () {
        calMonth++;
        if (calMonth > 11) { calMonth = 0; calYear++; }
        drawInlineCalendar();
      };
      document.getElementById("rd-cal-today").onclick = function () {
        dateEl.value = todayStr;
        var p = todayStr.split("-");
        calYear = Number(p[0]);
        calMonth = Number(p[1]) - 1;
        setStatus(statusEl, "", "info");
        drawInlineCalendar();
      };
      calHost.querySelectorAll("[data-cal-iso]").forEach(function (btn) {
        btn.onclick = function () {
          var chosen = btn.getAttribute("data-cal-iso");
          if (!chosen || chosen < todayStr) return;
          dateEl.value = chosen;
          setStatus(statusEl, "", "info");
          drawInlineCalendar();
        };
      });
    }

    dateEl.onchange = function () {
      if (dateEl.value) {
        var p = dateEl.value.split("-");
        if (p.length === 3) {
          calYear = Number(p[0]);
          calMonth = Number(p[1]) - 1;
        }
      }
      setStatus(statusEl, "", "info");
      drawInlineCalendar();
    };

    drawInlineCalendar();

    appEl.querySelectorAll("[data-pidx]").forEach(function (chip) {
      chip.onclick = function () {
        var s = PRESET_SLOTS[Number(chip.getAttribute("data-pidx"))];
        appEl.querySelectorAll("[data-pidx]").forEach(function (c) { c.classList.remove("active"); });
        chip.classList.add("active");
        startEl.value = s.startTime;
        startAp.value = s.startAmPm;
        endEl.value = s.endTime;
        endAp.value = s.endAmPm;
        setStatus(statusEl, "", "info");
      };
    });

    function saveDraft() {
      state.bookingDraft = {
        date: dateEl.value,
        room: m.code,
        capFilter: m.category,
        startTime: startEl.value.trim(),
        startAmPm: startAp.value,
        endTime: endEl.value.trim(),
        endAmPm: endAp.value
      };
    }

    document.getElementById("rd-check-btn").onclick = function () {
      saveDraft();
      if (!state.user) {
        setStatus(statusEl, "Selected " + m.code + " on " + dateEl.value + " (" + startEl.value + " " + startAp.value + " - " + endEl.value + " " + endAp.value + "). Sign in via the top-right Sign In button to run a live conflict check.", "info");
        return;
      }
      var btn = this;
      btn.disabled = true;
      setStatus(statusEl, "", "info");
      api("/api/rooms/availability", {
        method: "POST",
        body: state.bookingDraft
      }).then(function (data) {
        setStatus(statusEl, data.message, data.available ? "success" : "error");
      }).catch(function (err) {
        setStatus(statusEl, err.message, "error");
      }).finally(function () {
        btn.disabled = false;
      });
    };

    document.getElementById("rd-book-btn").onclick = function () {
      saveDraft();
      if (state.user) {
        state.activeTab = "book";
        state.tabHistory = [];
        renderDashboard();
      } else {
        renderLogin();
      }
    };
  }

  /* ---------------- E. PUBLIC MY BOOKINGS PAGE ---------------- */
  function renderMyBookingsPage() {
    var u = state.user;
    var html =
      '<section class="cs-page">' +
      '<div class="cs-container">' +
      '<div class="cs-page-head">' +
      '<div>' +
      '<span class="cs-badge cs-badge-info">Booking Management</span>' +
      '<h1>My Bookings</h1>' +
      '<p>Review today\'s reservations, upcoming accepted slots, and past 1-month booking activity.</p>' +
      '</div>' +
      (u ? '<button type="button" class="cs-btn cs-btn-primary" id="mb-open-dash">Open Full Dashboard &rarr;</button>' : '') +
      '</div>' +

      '<div class="cs-stats-grid" style="margin-bottom:24px;">' +
      '<div class="cs-stat-card"><span>Total (Past 1 Month)</span><strong id="mb-stat-total">0</strong><small>All tracked submissions</small></div>' +
      '<div class="cs-stat-card"><span>Accepted</span><strong id="mb-stat-acc" style="color:var(--success);">0</strong><small>Confirmed campus bookings</small></div>' +
      '<div class="cs-stat-card"><span>Pending</span><strong id="mb-stat-pend" style="color:var(--warning);">0</strong><small>Awaiting HOD approval</small></div>' +
      '<div class="cs-stat-card"><span>Cancelled</span><strong id="mb-stat-canc" style="color:var(--error);">0</strong><small>Cancelled bookings &amp; requests</small></div>' +
      '</div>' +

      '<div class="cs-card" style="margin-bottom:20px;">' +
      '<div class="card-head">' +
      '<div><h2>Today\'s Bookings</h2><p>Bookings and requests scheduled or updated today</p></div>' +
      '</div>' +
      '<div id="mb-today-host">' + (u ? renderSkeletonTable() : '<div class="empty-state">No active bookings in current view.</div>') + '</div>' +
      '</div>' +

      '<div class="cs-card">' +
      '<div class="card-head">' +
      '<div><h2>Booking History (Past 1 Month)</h2><p>Filter by status or search room and purpose</p></div>' +
      '</div>' +
      '<div class="cs-toolbar" style="margin-bottom:16px;">' +
      '<div class="cs-toolbar-controls">' +
      '<input class="cs-input" id="mb-search" type="search" placeholder="Search room or purpose…" style="flex:1 1 220px;">' +
      '<div class="cs-tab-pills" style="margin:0;">' +
      '<button type="button" class="cs-pill-btn active" data-bstat="All">All</button>' +
      '<button type="button" class="cs-pill-btn" data-bstat="Accepted">Accepted</button>' +
      '<button type="button" class="cs-pill-btn" data-bstat="Pending">Pending</button>' +
      '<button type="button" class="cs-pill-btn" data-bstat="Cancelled">Cancelled</button>' +
      '</div>' +
      '</div>' +
      '</div>' +
      '<div id="mb-hist-host">' + (u ? renderSkeletonTable() : '<div class="empty-state">No booking history found in current view.</div>') + '</div>' +
      '<div id="mb-hist-pg"></div>' +
      '</div>' +
      '</div>' +
      '</section>';

    renderPublicShell("bookings", "CampusSlot — My Bookings", html);
    window.scrollTo({ top: 0, behavior: "auto" });

    if (document.getElementById("mb-open-dash")) {
      document.getElementById("mb-open-dash").onclick = function () { renderDashboard(); };
    }
    if (!u) return;

    var allHist = [];
    var statusFilter = "All";
    var histPage = 1;
    var todayHost = document.getElementById("mb-today-host");
    var histHost = document.getElementById("mb-hist-host");
    var histPg = document.getElementById("mb-hist-pg");
    var searchInput = document.getElementById("mb-search");

    function drawTable(host, rows, includeBookedOn, emptyMsg) {
      if (!rows.length) {
        host.innerHTML = '<div class="empty-state">' + esc(emptyMsg) + '</div>';
        return;
      }
      host.innerHTML =
        '<div class="table-wrap"><table class="cs-table">' +
        '<thead><tr><th>Room</th><th>Purpose</th><th>Schedule</th>' + (includeBookedOn ? '<th>Booked On</th>' : '') + '<th>Status</th><th>Details</th></tr></thead>' +
        '<tbody>' +
        rows.map(function (r, idx) {
          return '<tr>' +
            '<td data-label="Room"><strong>' + esc(r.room) + '</strong></td>' +
            '<td data-label="Purpose">' + esc(r.purpose) + '</td>' +
            '<td data-label="Schedule">' + esc(r.schedule) + '</td>' +
            (includeBookedOn ? '<td data-label="Booked On">' + esc(r.bookedOn) + '</td>' : '') +
            '<td data-label="Status">' + statusBadgeHtml(r.status) + '</td>' +
            '<td data-label="Details"><button type="button" class="cs-btn cs-btn-secondary cs-btn-sm" data-rdetail="' + idx + '">View</button></td>' +
            '</tr>';
        }).join("") +
        '</tbody>' +
        '</table></div>';
      host.querySelectorAll("[data-rdetail]").forEach(function (btn) {
        btn.onclick = function () {
          var r = rows[Number(btn.getAttribute("data-rdetail"))];
          openDetailsModal("Booking Details", [
            ["Room", r.room || "-"],
            ["Purpose", r.purpose || "-"],
            ["Schedule", r.schedule || "-"],
            ["Booked On", r.bookedOn || "-"],
            ["Status", r.status || "Pending"]
          ]);
        };
      });
    }

    function drawHistory() {
      var q = searchInput.value.trim().toLowerCase();
      var filtered = allHist.filter(function (r) {
        if (statusFilter !== "All" && r.status !== statusFilter) return false;
        if (!q) return true;
        return (r.room || "").toLowerCase().indexOf(q) !== -1 || (r.purpose || "").toLowerCase().indexOf(q) !== -1;
      });
      var pState = paginateList(filtered, histPage, 8);
      histPage = pState.page;
      drawTable(histHost, pState.items, true, "No matching booking history found.");
      renderPaginationBar(histPg, pState, function (np) { histPage = np; drawHistory(); });
    }

    searchInput.oninput = function () { histPage = 1; drawHistory(); };
    appEl.querySelectorAll("[data-bstat]").forEach(function (btn) {
      btn.onclick = function () {
        appEl.querySelectorAll("[data-bstat]").forEach(function (b) { b.classList.remove("active"); });
        btn.classList.add("active");
        statusFilter = btn.getAttribute("data-bstat");
        histPage = 1;
        drawHistory();
      };
    });

    Promise.all([
      api("/api/bookings/today").catch(function () { return { items: [] }; }),
      api("/api/bookings/history").catch(function () { return { items: [] }; })
    ]).then(function (res) {
      var tRows = (res[0] && res[0].items) || [];
      allHist = (res[1] && res[1].items) || [];
      document.getElementById("mb-stat-total").textContent = String(allHist.length);
      document.getElementById("mb-stat-acc").textContent = String(allHist.filter(function (r) { return r.status === "Accepted"; }).length);
      document.getElementById("mb-stat-pend").textContent = String(allHist.filter(function (r) { return r.status === "Pending"; }).length);
      document.getElementById("mb-stat-canc").textContent = String(allHist.filter(function (r) { return r.status === "Cancelled"; }).length);
      drawTable(todayHost, tRows, false, "No bookings or requests for today.");
      drawHistory();
    });
  }

  /* ---------------- H. HOW IT WORKS PAGE ---------------- */
  function renderHowItWorksPage() {
    var html =
      '<section class="cs-page">' +
      '<div class="cs-container">' +
      '<div class="cs-page-head">' +
      '<div>' +
      '<span class="cs-badge cs-badge-info">Step-by-Step Guide</span>' +
      '<h1>How CampusSlot Works</h1>' +
      '<p>Understand room discovery, conflict prevention, role-based permissions, and booking management.</p>' +
      '</div>' +
      '<button type="button" class="cs-btn cs-btn-primary" id="hw-explore">Explore Rooms &rarr;</button>' +
      '</div>' +

      '<div class="cs-grid-3" style="margin-bottom:28px;">' +
      '<div class="cs-card"><span class="cs-step-num">01</span><h3>Finding a Room or Lab</h3><p>Browse 30 campus spaces across Building 1 Smart Classrooms, Building 2 Classrooms, Computing Labs (LB 1–14), and Seminar Hall (SR 1).</p></div>' +
      '<div class="cs-card"><span class="cs-step-num">02</span><h3>Checking Live Availability</h3><p>Pick a date and 12-hour AM/PM time slot (9:00 AM – 5:30 PM). CampusSlot checks both course timetables and booked campus slots.</p></div>' +
      '<div class="cs-card"><span class="cs-step-num">03</span><h3>Submitting &amp; Managing</h3><p>Faculty &amp; HOD bookings confirm immediately; students send requests up to 3 days ahead and track status from My Bookings.</p></div>' +
      '</div>' +

      '<div class="cs-card">' +
      '<h2 style="margin:0 0 12px;font-size:18px;color:var(--navy);">Role-Based Scheduling Rules</h2>' +
      '<div class="table-wrap"><table class="cs-table">' +
      '<thead><tr><th>Role</th><th>Classrooms &amp; Labs Limit</th><th>Seminar Hall (SR 1)</th><th>Confirmation Workflow</th></tr></thead>' +
      '<tbody>' +
      '<tr><td data-label="Role"><strong>Student</strong></td><td data-label="Classrooms & Labs">Up to 3 days in advance</td><td data-label="SR 1">Up to 1 month in advance</td><td data-label="Workflow">Sent to HOD for approval</td></tr>' +
      '<tr><td data-label="Role"><strong>Faculty</strong></td><td data-label="Classrooms & Labs">Up to 5 days in advance</td><td data-label="SR 1">Up to 1 month in advance</td><td data-label="Workflow">Confirmed immediately</td></tr>' +
      '<tr><td data-label="Role"><strong>HOD (Admin)</strong></td><td data-label="Classrooms & Labs">Unrestricted booking</td><td data-label="SR 1">Unrestricted booking</td><td data-label="Workflow">Confirmed immediately &amp; approves student requests</td></tr>' +
      '</tbody>' +
      '</table></div>' +
      '</div>' +
      '</div>' +
      '</section>';

    renderPublicShell("how", "CampusSlot — How It Works", html);
    window.scrollTo({ top: 0, behavior: "auto" });
    document.getElementById("hw-explore").onclick = function () {
      navigateHash("explore-rooms");
      renderExploreRoomsPage();
    };
  }

  /* ---------------- F. AUTHENTICATION (SIGN IN & SIGN UP) ---------------- */
  function renderLogin(noticeMsg) {
    state.view = "login";
    navigateHash("signin");
    document.title = "CampusSlot — Sign In";

    appEl.innerHTML =
      '<div class="hero-shell">' +
        '<div class="auth-split-shell">' +
          '<aside class="auth-aside">' +
            '<img class="auth-aside-img" src="/images/BCET.png" alt="Campus Academic Building">' +
            '<div class="auth-aside-content">' +
              '<span class="cs-badge cs-badge-info">CampusSlot Portal</span>' +
              '<h2>Welcome Back to Smart Campus</h2>' +
              '<p>Access your personalized classroom booking tools, live availability checks, and timetable schedule.</p>' +
            '</div>' +
          '</aside>' +
          '<div class="glass-card">' +
            '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="btn-back-home">&larr; Back to CampusSlot</button>' +
            '<div class="auth-header-row">' +
              '<div class="cs-brand-icon" aria-hidden="true">' + ICONS.gradCap + '</div>' +
              '<div><h1>Sign In</h1><p>Enter your campus account credentials to continue</p></div>' +
            '</div>' +
            '<form id="login-form" class="cs-form-stack">' +
              '<div class="cs-field">' +
                '<label for="login-email">Email Address</label>' +
                '<input class="cs-input" id="login-email" type="email" autocomplete="email" placeholder="name@example.com" required>' +
              '</div>' +
              '<div class="cs-field">' +
                '<label for="login-password">Password</label>' +
                '<div class="cs-input-pass-wrap">' +
                  '<input class="cs-input" id="login-password" type="password" autocomplete="current-password" placeholder="Enter your password" required>' +
                  '<button type="button" class="cs-pass-eye" id="login-eye" aria-label="Show password">' + ICONS.eye + '</button>' +
                '</div>' +
              '</div>' +
              '<div id="login-status" class="status-banner" hidden></div>' +
              '<button type="submit" class="cs-btn cs-btn-primary cs-btn-lg cs-btn-block" id="login-submit">Sign In</button>' +
            '</form>' +
            '<p class="auth-note">New to CampusSlot? <button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="login-to-signup" style="padding:0 4px;">Create an account</button>. Password resets are handled by the Campus Admin office.</p>' +
          '</div>' +
        '</div>' +
      '</div>';

    wirePasswordEye("login-eye", "login-password");
    document.getElementById("btn-back-home").onclick = function () { navigateHash("home"); renderLanding(); };
    document.getElementById("login-to-signup").onclick = renderSignup;

    var form = document.getElementById("login-form");
    var statusEl = document.getElementById("login-status");
    if (noticeMsg) setStatus(statusEl, noticeMsg, "info");

    function completeLogin(data) {
      state.user = data.user;
      state.activeTab = "profile";
      state.tabHistory = [];
      showToast("Signed in as " + state.user.name, "success");
      navigateHash("dashboard", true);
      renderDashboard();
    }

    form.onsubmit = function (e) {
      e.preventDefault();
      var btn = document.getElementById("login-submit");
      btn.disabled = true;
      setStatus(statusEl, "", "info");
      api("/api/login", {
        method: "POST",
        body: {
          email: document.getElementById("login-email").value.trim(),
          password: document.getElementById("login-password").value
        }
      }).then(completeLogin).catch(function (err) {
        btn.disabled = false;
        setStatus(statusEl, err.message, "error");
      });
    };
  }

  function renderSignup() {
    state.view = "signup";
    navigateHash("signup");
    document.title = "CampusSlot — Create Account";
    var roles = (state.meta && state.meta.roles) || ["HOD", "Faculty", "Student"];
    var programs = (state.meta && state.meta.programs) || ["B.Tech", "M.Tech", "Ph.D", "MBA", "BBA", "BCA", "Diploma"];
    var branches = (state.meta && state.meta.branches) || ["CSE", "CST", "IT", "CSE AI&ML", "Mechanical", "Civil", "ECE", "EEE"];

    appEl.innerHTML =
      '<div class="hero-shell">' +
      '<div class="auth-split-shell">' +
      '<aside class="auth-aside">' +
      '<img class="auth-aside-img" src="/images/img.jpg" alt="Campus Grounds">' +
      '<div class="auth-aside-content">' +
      '<span class="cs-badge cs-badge-info">Join CampusSlot</span>' +
      '<h2>Create Your Campus Account</h2>' +
      '<p>Students register with program &amp; roll number; Faculty and HOD register with staff ID.</p>' +
      '</div>' +
      '</aside>' +
      '<div class="glass-card">' +
      '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="btn-back-home">&larr; Back to CampusSlot</button>' +
      '<div class="auth-header-row">' +
      '<div class="cs-brand-icon" aria-hidden="true">' + ICONS.gradCap + '</div>' +
      '<div><h1>Get Started</h1><p>Register for HOD, Faculty, or Student portal access</p></div>' +
      '</div>' +
      '<form id="signup-form" class="cs-form-stack">' +
      '<div class="cs-form-grid-2">' +
      '<div class="cs-field"><label for="su-name">Full Name</label><input class="cs-input" id="su-name" type="text" placeholder="Enter your name" required></div>' +
      '<div class="cs-field"><label for="su-email">Email Address</label><input class="cs-input" id="su-email" type="email" placeholder="name@example.com" required></div>' +
      '<div class="cs-field"><label for="su-pass">Password</label><div class="cs-input-pass-wrap"><input class="cs-input" id="su-pass" type="password" placeholder="Create password" required><button type="button" class="cs-pass-eye" id="su-eye1" aria-label="Show password">' + ICONS.eye + '</button></div></div>' +
      '<div class="cs-field"><label for="su-cpass">Confirm Password</label><div class="cs-input-pass-wrap"><input class="cs-input" id="su-cpass" type="password" placeholder="Repeat password" required><button type="button" class="cs-pass-eye" id="su-eye2" aria-label="Show confirm password">' + ICONS.eye + '</button></div></div>' +
      '<div class="cs-field"><label for="su-role">Account Type</label>' +
      '<select class="cs-select" id="su-role" required><option value="">Select Role</option>' +
      roles.map(function (r) { return '<option value="' + esc(r) + '">' + esc(r) + '</option>'; }).join("") +
      '</select>' +
      '</div>' +
      '<div class="cs-field staff-only" hidden><label for="su-id">ID No.</label><input class="cs-input" id="su-id" type="text" placeholder="Enter ID No."></div>' +
      '<div class="cs-field student-only" hidden><label for="su-roll">Roll Number</label><input class="cs-input" id="su-roll" type="text" inputmode="numeric" placeholder="e.g., 2026001"></div>' +
      '<div class="cs-field student-only" hidden><label for="su-prog">Course / Program</label><select class="cs-select" id="su-prog"><option value="">Select Program</option>' +
      programs.map(function (p) { return '<option value="' + esc(p) + '">' + esc(p) + '</option>'; }).join("") +
      '</select></div>' +
      '<div class="cs-field student-only" hidden><label for="su-branch">Branch</label><select class="cs-select" id="su-branch"><option value="">Select Branch</option>' +
      branches.map(function (b) { return '<option value="' + esc(b) + '">' + esc(b) + '</option>'; }).join("") +
      '</select></div>' +
      '</div>' +
      '<div id="signup-status" class="status-banner" hidden></div>' +
      '<button type="submit" class="cs-btn cs-btn-primary cs-btn-lg cs-btn-block" id="signup-submit">Create Account</button>' +
      '</form>' +
      '<p class="auth-note">Already have an account? <button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="signup-to-login" style="padding:0 4px;">Sign In</button></p>' +
      '</div>' +
      '</div>' +
      '</div>';

    wirePasswordEye("su-eye1", "su-pass");
    wirePasswordEye("su-eye2", "su-cpass");
    document.getElementById("btn-back-home").onclick = function () { navigateHash("home"); renderLanding(); };
    document.getElementById("signup-to-login").onclick = function () { renderLogin(); };

    var roleSel = document.getElementById("su-role");
    var stuFields = appEl.querySelectorAll(".student-only");
    var staffFields = appEl.querySelectorAll(".staff-only");
    roleSel.onchange = function () {
      var r = roleSel.value;
      stuFields.forEach(function (el) { el.hidden = r !== "Student"; });
      staffFields.forEach(function (el) { el.hidden = !(r === "HOD" || r === "Faculty"); });
    };

    var form = document.getElementById("signup-form");
    var statusEl = document.getElementById("signup-status");
    form.onsubmit = function (e) {
      e.preventDefault();
      var btn = document.getElementById("signup-submit");
      btn.disabled = true;
      setStatus(statusEl, "", "info");
      api("/api/signup", {
        method: "POST",
        body: {
          name: document.getElementById("su-name").value.trim(),
          email: document.getElementById("su-email").value.trim(),
          password: document.getElementById("su-pass").value,
          confirmPassword: document.getElementById("su-cpass").value,
          userType: roleSel.value,
          idNo: document.getElementById("su-id").value.trim(),
          program: document.getElementById("su-prog").value,
          branch: document.getElementById("su-branch").value,
          rollNo: document.getElementById("su-roll").value.trim()
        }
      }).then(function (data) {
        state.user = data.user;
        state.activeTab = "profile";
        state.tabHistory = [];
        showToast("Account created! Welcome, " + state.user.name, "success");
        navigateHash("dashboard", true);
        renderDashboard();
      }).catch(function (err) {
        btn.disabled = false;
        setStatus(statusEl, err.message, "error");
      });
    };
  }

  /* ---------------- Logout & Live Calendar Modals ---------------- */
  function openLogoutModal() {
    openConfirmModal({
      title: "Sign Out of CampusSlot?",
      message: "You will return to the CampusSlot home page.",
      confirmLabel: "Sign Out",
      cancelLabel: "Stay Signed In",
      confirmCls: "cs-btn-danger",
      onConfirm: function () {
        api("/api/logout", { method: "POST" }).catch(function () { }).finally(function () {
          if (liveClockTimer) { clearInterval(liveClockTimer); liveClockTimer = null; }
          state.user = null;
          state.tabHistory = [];
          showToast("Signed out safely.", "info");
          navigateHash("home");
          renderLanding();
        });
      }
    });
  }

  function formatLiveClockText() {
    var d = new Date();
    var compact = window.innerWidth <= 639;
    var datePart = d.toLocaleDateString(undefined, compact
      ? { month: "short", day: "numeric" }
      : { weekday: "short", day: "2-digit", month: "short", year: "numeric" });
    var timePart = d.toLocaleTimeString(undefined, { hour: "2-digit", minute: "2-digit", second: "2-digit" });
    return datePart + " · " + timePart;
  }

  function openCalendarModal() {
    var now = new Date();
    var viewYear = now.getFullYear();
    var viewMonth = now.getMonth();

    function draw() {
      var today = new Date();
      var monthName = new Date(viewYear, viewMonth, 1).toLocaleDateString(undefined, { month: "long", year: "numeric" });
      var firstDow = new Date(viewYear, viewMonth, 1).getDay();
      var daysInMonth = new Date(viewYear, viewMonth + 1, 0).getDate();
      var dows = ["Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"];
      var cells = dows.map(function (d) { return '<div class="cal-dow">' + d + '</div>'; });
      for (var i = 0; i < firstDow; i++) cells.push('<div class="cal-cell"></div>');
      for (var day = 1; day <= daysInMonth; day++) {
        var isToday = (viewYear === today.getFullYear() && viewMonth === today.getMonth() && day === today.getDate());
        cells.push('<div class="cal-cell' + (isToday ? " cal-today" : "") + '">' + day + '</div>');
      }

      modalRoot.hidden = false;
      modalRoot.innerHTML =
        '<div class="calendar-sheet" role="dialog" aria-modal="true">' +
        '<div class="cal-header">' +
        '<div class="cal-month-title">' + esc(monthName) + '</div>' +
        '<div class="cal-nav">' +
        '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="cal-prev">&lsaquo;</button>' +
        '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="cal-today">Today</button>' +
        '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="cal-next">&rsaquo;</button>' +
        '<button type="button" class="cs-btn cs-btn-ghost cs-btn-sm" id="cal-close">&times;</button>' +
        '</div>' +
        '</div>' +
        '<div class="cal-grid">' + cells.join("") + '</div>' +
        '<div class="cal-footer">' +
        '<span>Today: ' + esc(today.toLocaleDateString(undefined, { weekday: "short", day: "numeric", month: "short", year: "numeric" })) + '</span>' +
        '<span>' + esc(today.toLocaleTimeString()) + '</span>' +
        '</div>' +
        '</div>';

      document.getElementById("cal-prev").onclick = function () { viewMonth--; if (viewMonth < 0) { viewMonth = 11; viewYear--; } draw(); };
      document.getElementById("cal-next").onclick = function () { viewMonth++; if (viewMonth > 11) { viewMonth = 0; viewYear++; } draw(); };
      document.getElementById("cal-today").onclick = function () { var t = new Date(); viewYear = t.getFullYear(); viewMonth = t.getMonth(); draw(); };
      document.getElementById("cal-close").onclick = closeModal;
    }

    modalRoot.onclick = function (ev) { if (ev.target === modalRoot) closeModal(); };
    draw();
  }

  /* ---------------- G. ROLE DASHBOARDS ---------------- */
  function renderDashboard() {
    if (!state.user) {
      renderLogin("Please sign in to open your CampusSlot dashboard.");
      return;
    }
    state.view = "dashboard";
    navigateHash("dashboard", (window.location.hash || "") === "");
    var u = state.user;
    var tabs = getTabsForRole(u.userType);
    var activeMeta = tabs.find(function (t) { return t.id === state.activeTab; }) || tabs[0];
    state.activeTab = activeMeta.id;
    document.title = "CampusSlot — " + u.userType + " Dashboard";

    appEl.innerHTML =
      '<div class="app-shell">' +
      '<aside class="sidebar">' +
      '<div class="sidebar-brand">' +
      '<span class="cs-brand-icon" aria-hidden="true">' + ICONS.gradCap + '</span>' +
      '<span class="cs-brand-text"><strong>CampusSlot</strong><span>' + esc(u.userType) + ' Portal</span></span>' +
      '</div>' +
      '<div class="sidebar-user">' +
      '<div class="avatar">' + esc(initials(u.name)) + '</div>' +
      '<div class="sidebar-user-meta">' +
      '<div class="sidebar-user-name">' + esc(u.name) + '</div>' +
      '<span class="cs-badge cs-badge-info" style="align-self:flex-start;">' + esc(u.userType) + '</span>' +
      '</div>' +
      '</div>' +
      '<nav class="sidebar-nav" aria-label="Dashboard Navigation">' +
      tabs.map(function (t) {
        return '<button type="button" class="nav-tab ' + (t.id === state.activeTab ? "active" : "") + '" data-tab="' + esc(t.id) + '">' +
          ICONS[t.icon] + '<span>' + esc(t.label) + '</span></button>';
      }).join("") +
      '</nav>' +
      '<button type="button" class="nav-tab" id="dash-go-public">' + ICONS.arrowRight + '<span>Public Site</span></button>' +
      '<button type="button" class="nav-tab nav-logout" id="sidebar-logout">' + ICONS.logout + '<span>Sign Out</span></button>' +
      '</aside>' +

      '<div class="main-column">' +
      '<header class="topbar">' +
      '<div class="topbar-left">' +
      '<button type="button" class="back-nav-btn" id="dash-back-btn" aria-label="Go back" title="Go back" hidden>' +
      ICONS.back + '<span class="back-nav-label">Back</span>' +
      '</button>' +
      '<div class="topbar-titles">' +
      '<h1 id="top-title">' + esc(activeMeta.title) + '</h1>' +
      '<p id="top-sub">' + esc(activeMeta.sub) + '</p>' +
      '</div>' +
      '</div>' +
      '<div class="topbar-right">' +
      '<button type="button" class="live-clock-btn" id="live-clock-btn" title="Open Calendar">' +
      '<span id="live-clock-text">' + esc(formatLiveClockText()) + '</span>' +
      '</button>' +
      '<button type="button" class="theme-toggle-btn" id="theme-toggle-btn" role="switch" aria-checked="' + (getStoredTheme() === "dark" ? "true" : "false") + '" aria-label="Toggle dark and light theme" title="' + (getStoredTheme() === "dark" ? "Switch to Light theme" : "Switch to Dark theme") + '">' +
      themeToggleInnerHtml(getStoredTheme() === "dark") +
      '</button>' +
      '<button type="button" class="cs-btn cs-btn-secondary cs-btn-sm mobile-signout-btn" id="mobile-logout">Sign Out</button>' +
      '</div>' +
      '</header>' +

      '<nav class="tablet-tabs" aria-label="Navigation">' +
      tabs.map(function (t) {
        return '<button type="button" class="tablet-tab-pill ' + (t.id === state.activeTab ? "active" : "") + '" data-tab="' + esc(t.id) + '">' +
          ICONS[t.icon] + '<span>' + esc(t.label) + '</span></button>';
      }).join("") +
      '</nav>' +

      '<main class="content-wrap" id="tab-content"></main>' +

      '<nav class="bottom-tabbar" aria-label="Mobile Tabs">' +
      tabs.map(function (t) {
        return '<button type="button" class="bottom-tab-item ' + (t.id === state.activeTab ? "active" : "") + '" data-tab="' + esc(t.id) + '">' +
          ICONS[t.icon] + '<span>' + esc(t.shortLabel) + '</span></button>';
      }).join("") +
      '</nav>' +
      '</div>' +
      '</div>';

    function navigateTab(nextTab, fromBack) {
      if (nextTab === state.activeTab) return;
      if (!fromBack) state.tabHistory.push(state.activeTab);
      state.activeTab = nextTab;
      syncTabHighlights(tabs);
      loadTabContent();
    }

    appEl.querySelectorAll("[data-tab]").forEach(function (btn) {
      btn.onclick = function () { navigateTab(btn.getAttribute("data-tab"), false); };
    });

    document.getElementById("dash-back-btn").onclick = function () {
      var target = state.tabHistory.length > 0 ? state.tabHistory.pop() : "profile";
      if (target === state.activeTab) target = "profile";
      navigateTab(target, true);
    };

    document.getElementById("dash-go-public").onclick = function () { navigateHash("home"); renderLanding(); };
    document.getElementById("sidebar-logout").onclick = openLogoutModal;
    document.getElementById("mobile-logout").onclick = openLogoutModal;
    document.getElementById("live-clock-btn").onclick = openCalendarModal;
    document.getElementById("theme-toggle-btn").onclick = function () {
      applyTheme(getStoredTheme() === "dark" ? "light" : "dark");
    };

    if (liveClockTimer) clearInterval(liveClockTimer);
    liveClockTimer = setInterval(function () {
      var el = document.getElementById("live-clock-text");
      if (el) el.textContent = formatLiveClockText();
    }, 1000);

    syncTabHighlights(tabs);
    loadTabContent();
  }

  function syncTabHighlights(tabs) {
    var activeMeta = tabs.find(function (t) { return t.id === state.activeTab; }) || tabs[0];
    document.getElementById("top-title").textContent = activeMeta.title;
    document.getElementById("top-sub").textContent = activeMeta.sub;
    appEl.querySelectorAll("[data-tab]").forEach(function (el) {
      el.classList.toggle("active", el.getAttribute("data-tab") === state.activeTab);
    });
    var backBtn = document.getElementById("dash-back-btn");
    if (backBtn) backBtn.hidden = (state.tabHistory.length === 0 && state.activeTab === "profile");
  }

  function loadTabContent() {
    var content = document.getElementById("tab-content");
    if (state.activeTab === "profile") renderProfileTab(content);
    else if (state.activeTab === "book") renderRoomTab(content, true);
    else if (state.activeTab === "availability") renderRoomTab(content, false);
    else if (state.activeTab === "mybookings") renderMyBookingsTab(content);
    else if (state.activeTab === "cancel") renderCancelBookingsTab(content);
    else if (state.activeTab === "requests") renderRequestsTab(content);
    else if (state.activeTab === "courses") {
      if (state.user.userType === "Faculty") renderFacultyCoursesTab(content);
      else renderStudentCoursesTab(content);
    }
    else if (state.activeTab === "search") renderSearchCoursesTab(content);
    else if (state.activeTab === "events") renderEventsTab(content);
  }

  /* ---------------- Profile & Booking History ---------------- */
  function renderProfileTab(container) {
    var u = state.user;
    var rows = [
      ["Full Name", u.name],
      ["Email ID", u.email],
      ["Account Type", u.userType]
    ];
    if (u.userType === "Student") {
      rows.push(["Course / Program", u.program || "-"]);
      rows.push(["Branch", u.branch || "-"]);
      rows.push(["Roll Number", u.rollNo || "-"]);
    } else if (u.idNo) {
      rows.push(["ID No.", u.idNo]);
    }

    container.innerHTML =
      '<div class="dash-section">' +
      '<div class="profile-top">' +
      '<div class="profile-identity">' +
      '<div class="avatar avatar-lg">' + esc(initials(u.name)) + '</div>' +
      '<div><h2>' + esc(u.name) + '</h2><p>' + esc(u.email) + '</p></div>' +
      '</div>' +
      '<span class="cs-badge cs-badge-info">' + esc(u.userType) + ' Account</span>' +
      '</div>' +
      rows.map(function (r) {
        return '<div class="kv-row"><div class="kv-key">' + esc(r[0]) + '</div><div class="kv-val">' + esc(r[1]) + '</div></div>';
      }).join("") +
      '<div class="kv-row">' +
      '<div class="kv-key">Password</div>' +
      '<div class="kv-val"><span id="prof-pass-val">&#8226;&#8226;&#8226;&#8226;&#8226;&#8226;&#8226;&#8226;</span>' +
      '<button type="button" class="cs-btn cs-btn-secondary cs-btn-sm" id="toggle-pass-btn">Show</button></div>' +
      '</div>' +
      '</div>' +

      '<div class="dash-section">' +
      '<div class="card-head"><div><h2>Booking History (Past 1 Month)</h2><p>All accepted, pending, and cancelled bookings over the past 30 days</p></div></div>' +
      '<div id="prof-history-host">' + renderSkeletonTable() + '</div>' +
      '</div>';

    var shown = false;
    document.getElementById("toggle-pass-btn").onclick = function () {
      shown = !shown;
      document.getElementById("prof-pass-val").textContent = shown ? u.password : "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022";
      this.textContent = shown ? "Hide" : "Show";
    };

    loadHistoryTable(document.getElementById("prof-history-host"), "/api/bookings/history", true, "No booking history in the past 1 month.");
  }

  function loadHistoryTable(host, endpoint, includeBookedOn, emptyMsg) {
    api(endpoint).then(function (data) {
      var rows = data.items || [];
      if (!rows.length) {
        host.innerHTML = '<div class="empty-state">' + esc(emptyMsg) + '</div>';
        return;
      }
      host.innerHTML =
        '<div class="table-wrap"><table class="cs-table">' +
        '<thead><tr><th>Room</th><th>Purpose</th><th>Schedule</th>' + (includeBookedOn ? '<th>Booked On</th>' : '') + '<th>Status</th><th>Action</th></tr></thead>' +
        '<tbody>' +
        rows.map(function (r, idx) {
          return '<tr>' +
            '<td data-label="Room"><strong>' + esc(r.room) + '</strong></td>' +
            '<td data-label="Purpose">' + esc(r.purpose) + '</td>' +
            '<td data-label="Schedule">' + esc(r.schedule) + '</td>' +
            (includeBookedOn ? '<td data-label="Booked On">' + esc(r.bookedOn) + '</td>' : '') +
            '<td data-label="Status">' + statusBadgeHtml(r.status) + '</td>' +
            '<td data-label="Details"><button type="button" class="cs-btn cs-btn-secondary cs-btn-sm" data-hdet="' + idx + '">View</button></td>' +
            '</tr>';
        }).join("") +
        '</tbody>' +
        '</table></div>';
      host.querySelectorAll("[data-hdet]").forEach(function (btn) {
        btn.onclick = function () {
          var r = rows[Number(btn.getAttribute("data-hdet"))];
          openDetailsModal("Booking Details", [
            ["Room", r.room || "-"],
            ["Purpose", r.purpose || "-"],
            ["Schedule", r.schedule || "-"],
            ["Booked On", r.bookedOn || "-"],
            ["Status", r.status || "Pending"]
          ]);
        };
      });
    }).catch(function (err) {
      host.innerHTML = '<div class="empty-state">' + esc(err.message) + '</div>';
    });
  }

  function renderMyBookingsTab(container) {
    container.innerHTML =
      '<div class="dash-section">' +
      '<div class="card-head"><div><h2>Today\'s Bookings</h2><p>All bookings and requests scheduled or updated today (accepted, pending, and cancelled)</p></div></div>' +
      '<div id="my-bookings-host">' + renderSkeletonTable() + '</div>' +
      '</div>';
    loadHistoryTable(document.getElementById("my-bookings-host"), "/api/bookings/today", false, "No bookings or requests for today.");
  }

  /* ---------------- D. STEP-BY-STEP BOOKING & AVAILABILITY FLOW ---------------- */
  function renderRoomTab(container, allowBooking) {
    var u = state.user;
    var capFilters = (state.meta && state.meta.capacityFilters) || DEFAULT_CAP_FILTERS;
    var roomsByCap = getRoomsByCapacity();
    var draft = state.bookingDraft || {};

    var title = !allowBooking ? "Room Availability & Explorer" : (u.userType === "Student" ? "Request a Classroom or Lab" : "Book a Classroom or Lab");
    var sub = "Hours: 9:00 AM – 5:30 PM · Students: 3 days · Faculty: 5 days · Seminar Hall (SR 1): 1 month advance.";

    container.innerHTML =
      '<div class="dash-section">' +
      '<div class="card-head"><div><h2>' + esc(title) + '</h2><p>' + esc(sub) + '</p></div></div>' +
      (allowBooking
        ? '<div class="cs-stepper">' +
        '<div class="cs-step-item active" id="step-1-ind"><span>01</span> Room, Date &amp; Time</div>' +
        '<div class="cs-step-item" id="step-2-ind"><span>02</span> Purpose &amp; Audience</div>' +
        '<div class="cs-step-item" id="step-3-ind"><span>03</span> Review &amp; Confirm</div>' +
        '</div>'
        : ''
      ) +
      '<div class="' + (allowBooking ? "cs-booking-layout" : "") + '">' +
      '<form id="room-form" class="cs-form-stack">' +
      '<div class="cs-form-grid-2">' +
      '<div class="cs-field">' +
      '<label for="rm-date">Date</label>' +
      '<input class="cs-input" id="rm-date" type="date" min="' + esc(todayIso()) + '" value="' + esc(draft.date || todayIso()) + '" required>' +
      '</div>' +
      '<div class="cs-field">' +
      '<label for="rm-cap">Building / Category</label>' +
      '<select class="cs-select" id="rm-cap">' +
      capFilters.map(function (c) { return '<option value="' + esc(c) + '"' + (draft.capFilter === c ? " selected" : "") + '>' + esc(c) + '</option>'; }).join("") +
      '</select>' +
      '</div>' +
      '<div class="cs-field">' +
      '<label for="rm-room">Room / Lab</label>' +
      '<select class="cs-select" id="rm-room" required></select>' +
      '</div>' +
      '<div class="cs-field">' +
      '<label>Preset Slot (Optional)</label>' +
      '<select class="cs-select" id="rm-preset"><option value="">Custom 12-hr time</option>' +
      PRESET_SLOTS.map(function (s, i) { return '<option value="' + i + '">' + esc(s.label) + '</option>'; }).join("") +
      '</select>' +
      '</div>' +
      '<div class="cs-field">' +
      '<label for="rm-start">Start Time (12-hr)</label>' +
      '<div class="time-12h-group">' +
      '<input class="cs-input" id="rm-start" type="text" inputmode="text" maxlength="5" autocomplete="off" pattern="^\\d{1,2}:\\d{2}$" title="Digits and colon only (hh:mm)" placeholder="09:30" value="' + esc(draft.startTime || "09:30") + '" required>' +
      '<select class="cs-select" id="rm-start-ampm" aria-label="Start AM or PM"><option value="AM">AM</option><option value="PM">PM</option></select>' +
      '</div>' +
      '</div>' +
      '<div class="cs-field">' +
      '<label for="rm-end">End Time (12-hr)</label>' +
      '<div class="time-12h-group">' +
      '<input class="cs-input" id="rm-end" type="text" inputmode="text" maxlength="5" autocomplete="off" pattern="^\\d{1,2}:\\d{2}$" title="Digits and colon only (hh:mm)" placeholder="11:10" value="' + esc(draft.endTime || "11:10") + '" required>' +
      '<select class="cs-select" id="rm-end-ampm" aria-label="End AM or PM"><option value="AM">AM</option><option value="PM">PM</option></select>' +
      '</div>' +
      '</div>' +
      (allowBooking ? '<div class="cs-field"><label for="rm-aud">Target Audience</label><input class="cs-input" id="rm-aud" type="text" placeholder="e.g., CSE 5th Sem Sec-A"></div>' : '') +
      (allowBooking ? '<div class="cs-field"><label for="rm-purpose">Purpose / Event Title</label><input class="cs-input" id="rm-purpose" type="text" placeholder="e.g., Guest Lecture / Lab Quiz"></div>' : '') +
      '</div>' +
      '<div id="room-status" class="status-banner" hidden></div>' +
      '<div class="action-bar">' +
      '<button type="button" class="cs-btn ' + (allowBooking ? "cs-btn-secondary" : "cs-btn-primary") + '" id="btn-check-avail">Check Availability</button>' +
      (allowBooking ? '<button type="submit" class="cs-btn cs-btn-primary" id="btn-submit-room">' + (u.userType === "Student" ? "Review &amp; Send Request" : "Review &amp; Book Room") + '</button>' : '') +
      '</div>' +
      '</form>' +

      (allowBooking
        ? '<aside class="cs-summary-box">' +
        '<h3>Live Booking Summary</h3>' +
        '<div class="modal-kv-list" id="rm-summary-list" style="margin-bottom:12px;"></div>' +
        '<div class="cs-badge ' + (u.userType === "Student" ? "cs-badge-warning" : "cs-badge-success") + '">' +
        (u.userType === "Student" ? "Requires HOD Approval" : "Direct Confirmation") +
        '</div>' +
        '</aside>'
        : ''
      ) +
      '</div>' +
      '</div>';

    var dateEl = document.getElementById("rm-date");
    var capEl = document.getElementById("rm-cap");
    var roomEl = document.getElementById("rm-room");
    var presetEl = document.getElementById("rm-preset");
    var startEl = document.getElementById("rm-start");
    var startAp = document.getElementById("rm-start-ampm");
    var endEl = document.getElementById("rm-end");
    var endAp = document.getElementById("rm-end-ampm");
    var statusEl = document.getElementById("room-status");
    if (draft.startAmPm) startAp.value = draft.startAmPm;
    if (draft.endAmPm) endAp.value = draft.endAmPm;

    function refillRooms(preferCode) {
      var key = capEl.value === "All Rooms" ? "all" : capEl.value;
      var list = roomsByCap[key] || roomsByCap.all || [];
      var prev = preferCode || roomEl.value;
      roomEl.innerHTML = '<option value="">Select Room</option>' + list.map(function (r) {
        return '<option value="' + esc(r) + '">' + esc(r) + '</option>';
      }).join("");
      if (prev && list.indexOf(prev) !== -1) roomEl.value = prev;
      else if (list.length) roomEl.value = list[0];
      updateSummary();
    }

    function updateSummary() {
      if (!allowBooking) return;
      var audEl = document.getElementById("rm-aud");
      var purpEl = document.getElementById("rm-purpose");
      var sList = document.getElementById("rm-summary-list");
      var s1 = document.getElementById("step-1-ind");
      var s2 = document.getElementById("step-2-ind");
      var s3 = document.getElementById("step-3-ind");
      var step1Ok = !!(dateEl.value && roomEl.value && startEl.value.trim() && endEl.value.trim());
      var step2Ok = !!(audEl && audEl.value.trim() && purpEl && purpEl.value.trim());
      if (s1) s1.className = "cs-step-item " + (step1Ok ? "done" : "active");
      if (s2) s2.className = "cs-step-item " + (step2Ok ? "done" : (step1Ok ? "active" : ""));
      if (s3) s3.className = "cs-step-item " + (step1Ok && step2Ok ? "active" : "");

      if (sList) {
        sList.innerHTML =
          '<div class="modal-kv-item"><span>Date</span><strong>' + esc(dateEl.value || "-") + '</strong></div>' +
          '<div class="modal-kv-item"><span>Room</span><strong>' + esc(roomEl.value || "-") + '</strong></div>' +
          '<div class="modal-kv-item"><span>Time Slot</span><strong>' + esc((startEl.value || "-") + " " + startAp.value + " – " + (endEl.value || "-") + " " + endAp.value) + '</strong></div>' +
          '<div class="modal-kv-item"><span>Audience</span><strong>' + esc((audEl && audEl.value.trim()) || "-") + '</strong></div>' +
          '<div class="modal-kv-item"><span>Purpose</span><strong>' + esc((purpEl && purpEl.value.trim()) || "-") + '</strong></div>';
      }
    }

    capEl.onchange = function () { refillRooms(); };
    refillRooms(draft.room);
    bindTimeColonFilter(startEl);
    bindTimeColonFilter(endEl);

    presetEl.onchange = function () {
      if (presetEl.value === "") return;
      var s = PRESET_SLOTS[Number(presetEl.value)];
      if (s) {
        startEl.value = s.startTime;
        startAp.value = s.startAmPm;
        endEl.value = s.endTime;
        endAp.value = s.endAmPm;
        updateSummary();
      }
    };

    [dateEl, roomEl, startEl, startAp, endEl, endAp].forEach(function (el) { el.addEventListener("input", updateSummary); el.addEventListener("change", updateSummary); });
    if (allowBooking) {
      document.getElementById("rm-aud").addEventListener("input", updateSummary);
      document.getElementById("rm-purpose").addEventListener("input", updateSummary);
    }
    updateSummary();

    function payload() {
      return {
        date: dateEl.value,
        room: roomEl.value,
        startTime: startEl.value.trim(),
        startAmPm: startAp.value,
        endTime: endEl.value.trim(),
        endAmPm: endAp.value,
        audience: allowBooking ? document.getElementById("rm-aud").value.trim() : "",
        purpose: allowBooking ? document.getElementById("rm-purpose").value.trim() : ""
      };
    }

    document.getElementById("btn-check-avail").onclick = function () {
      var btn = this;
      btn.disabled = true;
      setStatus(statusEl, "", "info");
      api("/api/rooms/availability", { method: "POST", body: payload() }).then(function (data) {
        setStatus(statusEl, data.message, data.available ? "success" : "error");
      }).catch(function (err) {
        setStatus(statusEl, err.message, "error");
      }).finally(function () {
        btn.disabled = false;
      });
    };

    if (allowBooking) {
      document.getElementById("room-form").onsubmit = function (e) {
        e.preventDefault();
        var body = payload();
        openConfirmModal({
          title: u.userType === "Student" ? "Confirm Room Request?" : "Confirm Room Booking?",
          message: "Please verify your slot details before submitting.",
          kvRows: [
            ["Room", body.room || "-"],
            ["Date", body.date || "-"],
            ["Time", body.startTime + " " + body.startAmPm + " – " + body.endTime + " " + body.endAmPm],
            ["Audience", body.audience || "-"],
            ["Purpose", body.purpose || "-"]
          ],
          confirmLabel: u.userType === "Student" ? "Send Request" : "Book Now",
          onConfirm: function () {
            var btn = document.getElementById("btn-submit-room");
            btn.disabled = true;
            setStatus(statusEl, "", "info");
            api("/api/rooms/book", { method: "POST", body: body }).then(function (data) {
              setStatus(statusEl, data.message, "success");
              showToast(data.message, "success");
              state.bookingDraft.room = body.room;
            }).catch(function (err) {
              setStatus(statusEl, err.message, "error");
            }).finally(function () {
              btn.disabled = false;
            });
          }
        });
      };
    }
  }

  /* ---------------- Faculty / HOD Booking & Request Management ---------------- */
  function renderCancelBookingsTab(container) {
    container.innerHTML =
      '<div class="dash-section">' +
      '<div class="card-head"><div><h2>Manage Room Bookings</h2><p>Search active bookings and cancel custom slots (timetable classes are protected).</p></div></div>' +
      '<div class="cs-toolbar">' +
      '<div class="cs-toolbar-controls">' +
      '<input class="cs-input" id="cb-search" type="search" placeholder="Search by room, purpose, or booked by…" style="flex:1 1 220px;">' +
      '<select class="cs-select" id="cb-filter" style="flex:0 1 190px;">' +
      '<option value="all">All Bookings</option>' +
      '<option value="custom">Cancellable Only</option>' +
      '<option value="protected">Timetable Protected</option>' +
      '</select>' +
      '</div>' +
      '<button type="button" class="cs-btn cs-btn-danger" id="btn-cancel-selected">Cancel Selected</button>' +
      '</div>' +
      '<div id="cancel-status" class="status-banner" style="margin-bottom:14px;" hidden></div>' +
      '<div id="cancel-table-host">' + renderSkeletonTable() + '</div>' +
      '<div id="cancel-pg-host"></div>' +
      '</div>';

    var host = document.getElementById("cancel-table-host");
    var pgHost = document.getElementById("cancel-pg-host");
    var statusEl = document.getElementById("cancel-status");
    var searchEl = document.getElementById("cb-search");
    var filterEl = document.getElementById("cb-filter");
    var allRows = [];
    var page = 1;

    function draw() {
      var q = searchEl.value.trim().toLowerCase();
      var f = filterEl.value;
      var filtered = allRows.filter(function (r) {
        if (f === "custom" && !r.canCancel) return false;
        if (f === "protected" && r.canCancel) return false;
        if (!q) return true;
        return (r.room || "").toLowerCase().indexOf(q) !== -1 ||
          (r.purpose || "").toLowerCase().indexOf(q) !== -1 ||
          (r.bookedBy || "").toLowerCase().indexOf(q) !== -1;
      });
      if (!filtered.length) {
        host.innerHTML = '<div class="empty-state">No bookings match your filters.</div>';
        pgHost.innerHTML = "";
        return;
      }
      var pState = paginateList(filtered, page, 10);
      page = pState.page;
      host.innerHTML =
        '<div class="table-wrap"><table class="cs-table">' +
        '<thead><tr><th>Room</th><th>Purpose</th><th>Schedule</th><th>Booked By</th><th>Select</th></tr></thead>' +
        '<tbody>' +
        pState.items.map(function (r) {
          return '<tr>' +
            '<td data-label="Room"><strong>' + esc(r.room) + '</strong></td>' +
            '<td data-label="Purpose">' + esc(r.purpose) + '</td>' +
            '<td data-label="Schedule">' + esc(r.schedule) + '</td>' +
            '<td data-label="Booked By"><span class="cs-badge ' + (r.canCancel ? "cs-badge-info" : "cs-badge-muted") + '">' + esc(r.bookedBy) + '</span></td>' +
            '<td data-label="Select">' + (r.canCancel
              ? '<input type="checkbox" class="apple-check cancel-cb" value="' + r.index + '" aria-label="Select ' + esc(r.room) + '">'
              : '<span class="cs-badge cs-badge-muted">Protected</span>') + '</td>' +
            '</tr>';
        }).join("") +
        '</tbody>' +
        '</table></div>';
      renderPaginationBar(pgHost, pState, function (np) { page = np; draw(); });
    }

    function load() {
      api("/api/bookings").then(function (data) {
        allRows = data.bookings || [];
        draw();
      }).catch(function (err) {
        host.innerHTML = '<div class="empty-state">' + esc(err.message) + '</div>';
      });
    }

    searchEl.oninput = function () { page = 1; draw(); };
    filterEl.onchange = function () { page = 1; draw(); };

    document.getElementById("btn-cancel-selected").onclick = function () {
      var checked = Array.prototype.slice.call(host.querySelectorAll(".cancel-cb:checked")).map(function (c) { return Number(c.value); });
      if (!checked.length) {
        setStatus(statusEl, "Select one or more non-timetable bookings to cancel.", "info");
        return;
      }
      openConfirmModal({
        title: "Cancel Selected Booking(s)?",
        message: "This will release " + checked.length + " selected reservation(s) and mark them Cancelled in booking history.",
        confirmLabel: "Confirm Cancel",
        confirmCls: "cs-btn-danger",
        onConfirm: function () {
          var btn = document.getElementById("btn-cancel-selected");
          btn.disabled = true;
          api("/api/bookings/cancel", { method: "POST", body: { indices: checked } }).then(function (data) {
            setStatus(statusEl, data.message, "success");
            showToast(data.message, "success");
            load();
          }).catch(function (err) {
            setStatus(statusEl, err.message, "error");
          }).finally(function () {
            btn.disabled = false;
          });
        }
      });
    };

    load();
  }

  function renderRequestsTab(container) {
    var totalRooms = (getRoomsByCapacity().all || DEFAULT_ALL_ROOMS).length;
    container.innerHTML =
      '<div class="cs-stats-grid">' +
      '<div class="cs-stat-card"><span>Campus Rooms</span><strong>' + esc(String(totalRooms)) + '</strong><small>Active lecture halls &amp; labs</small></div>' +
      '<div class="cs-stat-card"><span>Pending Approvals</span><strong id="hod-k-pend" style="color:var(--warning);">—</strong><small>Student requests awaiting review</small></div>' +
      '<div class="cs-stat-card"><span>Total Booked Slots</span><strong id="hod-k-book">—</strong><small>Timetable + custom reservations</small></div>' +
      '<div class="cs-stat-card"><span>Custom Reservations</span><strong id="hod-k-cust" style="color:var(--success);">—</strong><small>Cancellable event bookings</small></div>' +
      '</div>' +

      '<div class="dash-section">' +
      '<div class="card-head">' +
      '<div><h2>Pending Student Requests</h2><p>Approve or cancel incoming room requests (older than 5 days auto-cleared)</p></div>' +
      '<div style="display:flex;gap:8px;flex-wrap:wrap;">' +
      '<button type="button" class="cs-btn cs-btn-danger cs-btn-sm" id="btn-cancel-req">Cancel Request</button>' +
      '<button type="button" class="cs-btn cs-btn-success cs-btn-sm" id="btn-accept-req">Accept Selected</button>' +
      '</div>' +
      '</div>' +
      '<div id="req-status" class="status-banner" style="margin-bottom:12px;" hidden></div>' +
      '<div id="req-table-host">' + renderSkeletonTable() + '</div>' +
      '</div>' +

      '<div class="dash-section">' +
      '<div class="card-head">' +
      '<div><h2>All Booked Rooms</h2><p>Search bookings or cancel confirmed custom reservations</p></div>' +
      '<button type="button" class="cs-btn cs-btn-danger cs-btn-sm" id="btn-cancel-booked">Cancel Booking</button>' +
      '</div>' +
      '<div class="search-bar"><input class="cs-input" id="hod-b-search" type="search" placeholder="Search room, purpose, or booked by…"></div>' +
      '<div id="hod-booked-status" class="status-banner" style="margin-bottom:12px;" hidden></div>' +
      '<div id="hod-booked-host">' + renderSkeletonTable() + '</div>' +
      '<div id="hod-booked-pg"></div>' +
      '</div>';

    var reqHost = document.getElementById("req-table-host");
    var reqStatus = document.getElementById("req-status");
    var bookedHost = document.getElementById("hod-booked-host");
    var bookedPg = document.getElementById("hod-booked-pg");
    var bookedStatus = document.getElementById("hod-booked-status");
    var bSearch = document.getElementById("hod-b-search");
    var allBooked = [];
    var bPage = 1;

    function loadRequests() {
      api("/api/requests").then(function (data) {
        var rows = data.requests || [];
        document.getElementById("hod-k-pend").textContent = String(rows.length);
        if (!rows.length) {
          reqHost.innerHTML = '<div class="empty-state">No pending student room requests.</div>';
          return;
        }
        reqHost.innerHTML =
          '<div class="table-wrap"><table class="cs-table">' +
          '<thead><tr><th>Room</th><th>Purpose</th><th>Schedule</th><th>Requested By</th><th>Select</th></tr></thead>' +
          '<tbody>' +
          rows.map(function (r) {
            return '<tr>' +
              '<td data-label="Room"><strong>' + esc(r.room) + '</strong></td>' +
              '<td data-label="Purpose">' + esc(r.purpose) + '</td>' +
              '<td data-label="Schedule">' + esc(r.schedule) + '</td>' +
              '<td data-label="Requested By">' + esc(r.bookedBy) + '</td>' +
              '<td data-label="Select"><input type="checkbox" class="apple-check req-cb" value="' + r.index + '" aria-label="Select request"></td>' +
              '</tr>';
          }).join("") +
          '</tbody>' +
          '</table></div>';
      }).catch(function (err) {
        reqHost.innerHTML = '<div class="empty-state">' + esc(err.message) + '</div>';
      });
    }

    function drawBooked() {
      var q = bSearch.value.trim().toLowerCase();
      var filtered = allBooked.filter(function (r) {
        if (!q) return true;
        return (r.room || "").toLowerCase().indexOf(q) !== -1 ||
          (r.purpose || "").toLowerCase().indexOf(q) !== -1 ||
          (r.bookedBy || "").toLowerCase().indexOf(q) !== -1;
      });
      if (!filtered.length) {
        bookedHost.innerHTML = '<div class="empty-state">No matching room bookings found.</div>';
        bookedPg.innerHTML = "";
        return;
      }
      var pState = paginateList(filtered, bPage, 10);
      bPage = pState.page;
      bookedHost.innerHTML =
        '<div class="table-wrap"><table class="cs-table">' +
        '<thead><tr><th>Room</th><th>Purpose</th><th>Schedule</th><th>Booked By</th><th>Cancel</th></tr></thead>' +
        '<tbody>' +
        pState.items.map(function (r) {
          return '<tr>' +
            '<td data-label="Room"><strong>' + esc(r.room) + '</strong></td>' +
            '<td data-label="Purpose">' + esc(r.purpose) + '</td>' +
            '<td data-label="Schedule">' + esc(r.schedule) + '</td>' +
            '<td data-label="Booked By"><span class="cs-badge ' + (r.canCancel ? "cs-badge-info" : "cs-badge-muted") + '">' + esc(r.bookedBy) + '</span></td>' +
            '<td data-label="Cancel">' + (r.canCancel
              ? '<input type="checkbox" class="apple-check hod-booked-cb" value="' + r.index + '" aria-label="Select booking">'
              : '<span class="cs-badge cs-badge-muted">Protected</span>') + '</td>' +
            '</tr>';
        }).join("") +
        '</tbody>' +
        '</table></div>';
      renderPaginationBar(bookedPg, pState, function (np) { bPage = np; drawBooked(); });
    }

    function loadBooked() {
      api("/api/bookings").then(function (data) {
        allBooked = data.bookings || [];
        document.getElementById("hod-k-book").textContent = String(allBooked.length);
        document.getElementById("hod-k-cust").textContent = String(allBooked.filter(function (r) { return r.canCancel; }).length);
        drawBooked();
      }).catch(function (err) {
        bookedHost.innerHTML = '<div class="empty-state">' + esc(err.message) + '</div>';
      });
    }

    bSearch.oninput = function () { bPage = 1; drawBooked(); };

    document.getElementById("btn-cancel-req").onclick = function () {
      var checked = Array.prototype.slice.call(reqHost.querySelectorAll(".req-cb:checked")).map(function (c) { return Number(c.value); });
      if (!checked.length) { setStatus(reqStatus, "Select one or more requests to cancel.", "info"); return; }
      openConfirmModal({
        title: "Cancel Selected Student Request(s)?",
        message: "Decline " + checked.length + " student request(s) and notify as Cancelled in student booking history?",
        confirmLabel: "Cancel Request(s)",
        confirmCls: "cs-btn-danger",
        onConfirm: function () {
          api("/api/requests/cancel", { method: "POST", body: { indices: checked } }).then(function (data) {
            setStatus(reqStatus, data.message, "success");
            showToast(data.message, "info");
            loadRequests();
          }).catch(function (err) { setStatus(reqStatus, err.message, "error"); });
        }
      });
    };

    document.getElementById("btn-accept-req").onclick = function () {
      var checked = Array.prototype.slice.call(reqHost.querySelectorAll(".req-cb:checked")).map(function (c) { return Number(c.value); });
      if (!checked.length) { setStatus(reqStatus, "Select one or more requests to approve.", "info"); return; }
      api("/api/requests/accept", { method: "POST", body: { indices: checked } }).then(function (data) {
        setStatus(reqStatus, data.message, "success");
        showToast(data.message, "success");
        loadRequests();
        loadBooked();
      }).catch(function (err) { setStatus(reqStatus, err.message, "error"); });
    };

    document.getElementById("btn-cancel-booked").onclick = function () {
      var checked = Array.prototype.slice.call(bookedHost.querySelectorAll(".hod-booked-cb:checked")).map(function (c) { return Number(c.value); });
      if (!checked.length) { setStatus(bookedStatus, "Select one or more bookings to cancel.", "info"); return; }
      openConfirmModal({
        title: "Cancel Active Booking(s)?",
        message: "Release " + checked.length + " confirmed room booking(s)?",
        confirmLabel: "Cancel Booking(s)",
        confirmCls: "cs-btn-danger",
        onConfirm: function () {
          api("/api/bookings/cancel", { method: "POST", body: { indices: checked } }).then(function (data) {
            setStatus(bookedStatus, data.message, "success");
            showToast(data.message, "info");
            loadBooked();
          }).catch(function (err) { setStatus(bookedStatus, err.message, "error"); });
        }
      });
    };

    loadRequests();
    loadBooked();
  }

  /* ---------------- Courses & Events ---------------- */
  function renderCourseListCard(container, title, subtitle, endpoint, emptyMsg) {
    container.innerHTML =
      '<div class="dash-section">' +
      '<div class="card-head"><div><h2>' + esc(title) + '</h2><p>' + esc(subtitle) + '</p></div></div>' +
      '<div id="course-list-host">' + renderSkeletonTable() + '</div>' +
      '</div>';

    var host = document.getElementById("course-list-host");
    api(endpoint).then(function (data) {
      var list = data.courses || [];
      if (!list.length) { host.innerHTML = '<div class="empty-state">' + esc(emptyMsg) + '</div>'; return; }
      host.innerHTML =
        '<div class="table-wrap"><table class="cs-table">' +
        '<thead><tr><th>Course</th><th>Time Slots</th><th>Rooms</th></tr></thead>' +
        '<tbody>' +
        list.map(function (c) {
          var slotsHtml = (c.slots || []).map(function (s) { return '<span class="slot-line">' + esc(s.dayLabel) + ' &middot; ' + esc(s.time) + '</span>'; }).join("");
          var roomsHtml = (c.slots || []).map(function (s) { return '<span class="slot-line">' + esc(s.room) + '</span>'; }).join("");
          return '<tr>' +
            '<td data-label="Course"><strong>' + esc(c.name) + '</strong>' + (c.type ? ' <span class="cs-badge cs-badge-muted">' + esc(c.type) + '</span>' : '') + '</td>' +
            '<td data-label="Time Slots">' + (slotsHtml || "-") + '</td>' +
            '<td data-label="Rooms">' + (roomsHtml || "-") + '</td>' +
            '</tr>';
        }).join("") +
        '</tbody>' +
        '</table></div>';
    }).catch(function (err) { host.innerHTML = '<div class="empty-state">' + esc(err.message) + '</div>'; });
  }

  function renderFacultyCoursesTab(container) {
    renderCourseListCard(container, "Teaching Schedule", "Courses matching instructor name: " + state.user.name, "/api/faculty/courses", "No courses currently match your instructor name.");
  }

  function renderStudentCoursesTab(container) {
    renderCourseListCard(container, "Registered Courses", "Courses currently enrolled in your timetable", "/api/student/courses", "No registered courses yet. Use Search Courses to enroll in electives.");
  }

  function renderSearchCoursesTab(container) {
    container.innerHTML =
      '<div class="dash-section">' +
      '<div class="card-head"><div><h2>Course Directory</h2><p>Search courses by keyword and register for available electives</p></div></div>' +
      '<form id="course-search-form" class="search-bar">' +
      '<input class="cs-input" id="search-kw" type="search" placeholder="Search by keyword (e.g., design, systems, algorithms)…">' +
      '<button type="submit" class="cs-btn cs-btn-primary">Search</button>' +
      '</form>' +
      '<div id="search-table-host">' + renderSkeletonTable() + '</div>' +
      '<div class="action-bar-between">' +
      '<div id="search-status" class="status-banner" hidden></div>' +
      '<button type="button" class="cs-btn cs-btn-success" id="btn-register-courses">Register Selected</button>' +
      '</div>' +
      '</div>';

    var host = document.getElementById("search-table-host");
    var statusEl = document.getElementById("search-status");
    var kwInput = document.getElementById("search-kw");

    function runSearch(q) {
      api("/api/courses/search?q=" + encodeURIComponent(q || "")).then(function (data) {
        var rows = data.courses || [];
        state.courseResults = rows;
        if (!rows.length) {
          host.innerHTML = '<div class="empty-state">No matching courses found.</div>';
          setStatus(statusEl, "No courses matched \"" + (q || "") + "\".", "info");
          return;
        }
        host.innerHTML =
          '<div class="table-wrap"><table class="cs-table">' +
          '<thead><tr><th>Course</th><th>Schedule &amp; Room</th><th>Post Conditions</th><th>Register</th></tr></thead>' +
          '<tbody>' +
          rows.map(function (c) {
            var schedHtml = (c.slots || []).map(function (s) {
              var roomNote = s.room && s.room !== "-" ? " (" + esc(s.room) + ")" : "";
              return '<span class="slot-line">' + esc(s.dayLabel) + ' &middot; ' + esc(s.time) + roomNote + '</span>';
            }).join("");
            var pcHtml = '<div class="pc-pills">' + (c.postConditions || []).map(function (p) { return '<span class="pc-tag">' + esc(p) + '</span>'; }).join("") + '</div>';
            var actionHtml = !c.elective
              ? '<span class="cs-badge cs-badge-muted">Mandatory</span>'
              : (c.registered ? '<span class="cs-badge cs-badge-success">Enrolled</span>' : '<input type="checkbox" class="apple-check reg-cb" value="' + esc(c.name) + '">');
            return '<tr>' +
              '<td data-label="Course"><strong>' + esc(c.name) + '</strong><div style="margin-top:4px;"><span class="cs-badge cs-badge-info">' + esc(c.type || "Course") + '</span></div></td>' +
              '<td data-label="Schedule">' + (schedHtml || "-") + '</td>' +
              '<td data-label="Topics">' + (pcHtml || "-") + '</td>' +
              '<td data-label="Register">' + actionHtml + '</td>' +
              '</tr>';
          }).join("") +
          '</tbody>' +
          '</table></div>';
        setStatus(statusEl, "Showing " + rows.length + " matching course(s). Mandatory courses cannot be toggled.", "info");
      }).catch(function (err) { host.innerHTML = '<div class="empty-state">' + esc(err.message) + '</div>'; });
    }

    document.getElementById("course-search-form").onsubmit = function (e) { e.preventDefault(); runSearch(kwInput.value.trim()); };
    document.getElementById("btn-register-courses").onclick = function () {
      var names = Array.prototype.slice.call(host.querySelectorAll(".reg-cb:checked")).map(function (c) { return c.value; });
      if (!names.length) { setStatus(statusEl, "Select an elective course to register.", "error"); return; }
      var btn = this;
      btn.disabled = true;
      api("/api/student/register", { method: "POST", body: { courseNames: names } }).then(function (data) {
        setStatus(statusEl, data.message, "success");
        showToast(data.message, "success");
        setTimeout(function () { runSearch(kwInput.value.trim()); }, 50);
      }).catch(function (err) { setStatus(statusEl, err.message, "error"); })
        .finally(function () { btn.disabled = false; });
    };

    runSearch("");
  }

  function renderEventsTab(container) {
    container.innerHTML =
      '<div class="dash-section">' +
      '<div class="card-head"><div><h2>Upcoming Campus Events</h2><p>Approved special events and room reservations across campus</p></div></div>' +
      '<div class="search-bar"><input class="cs-input" id="ev-search" type="search" placeholder="Filter events by room, purpose, or organizer…"></div>' +
      '<div id="events-table-host">' + renderSkeletonTable() + '</div>' +
      '</div>';

    var host = document.getElementById("events-table-host");
    var evSearch = document.getElementById("ev-search");
    var allEvents = [];

    function draw() {
      var q = evSearch.value.trim().toLowerCase();
      var list = allEvents.filter(function (ev) {
        if (!q) return true;
        return (ev.room || "").toLowerCase().indexOf(q) !== -1 ||
          (ev.purpose || "").toLowerCase().indexOf(q) !== -1 ||
          (ev.bookedBy || "").toLowerCase().indexOf(q) !== -1;
      });
      if (!list.length) { host.innerHTML = '<div class="empty-state">No upcoming campus events found.</div>'; return; }
      host.innerHTML =
        '<div class="table-wrap"><table class="cs-table">' +
        '<thead><tr><th>Room</th><th>Purpose</th><th>Schedule</th><th>Booked By</th></tr></thead>' +
        '<tbody>' +
        list.map(function (ev) {
          return '<tr>' +
            '<td data-label="Room"><strong>' + esc(ev.room) + '</strong></td>' +
            '<td data-label="Purpose">' + esc(ev.purpose) + '</td>' +
            '<td data-label="Schedule">' + esc(ev.schedule) + '</td>' +
            '<td data-label="Booked By">' + esc(ev.bookedBy) + '</td>' +
            '</tr>';
        }).join("") +
        '</tbody>' +
        '</table></div>';
    }

    evSearch.oninput = draw;
    api("/api/events").then(function (data) {
      allEvents = data.events || [];
      draw();
    }).catch(function (err) { host.innerHTML = '<div class="empty-state">' + esc(err.message) + '</div>'; });
  }

  /* ---------------- Boot & Router ---------------- */
  function routeFromHash(force) {
    var raw = window.location.hash || "";
    if (!force && raw === lastRoutedHash) return;
    lastRoutedHash = raw;
    var h = raw.replace(/^#/, "");
    if (h === "explore-rooms") { renderExploreRoomsPage(); return; }
    if (h === "my-bookings") { renderMyBookingsPage(); return; }
    if (h === "how-it-works") { renderHowItWorksPage(); return; }
    if (h.indexOf("room-") === 0) { renderRoomDetailsPage(decodeURIComponent(h.slice(5))); return; }
    if (h === "signin") { renderLogin(); return; }
    if (h === "signup") { renderSignup(); return; }
    if (h === "home") { renderLanding(); return; }
    if (h === "dashboard" && state.user) { renderDashboard(); return; }
    if (state.user) { renderDashboard(); return; }
    renderLanding();
  }

  function boot() {
    Promise.all([
      api("/api/meta").catch(function () { return null; }),
      api("/api/me").catch(function () { return null; })
    ]).then(function (results) {
      state.meta = results[0];
      var me = results[1];
      if (me && me.user) {
        state.user = me.user;
      }
      routeFromHash(true);
    });
  }

  window.addEventListener("popstate", function () { routeFromHash(false); });
  window.addEventListener("hashchange", function () { routeFromHash(false); });

  boot();
})();
