import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-app.js";
import { getFirestore, doc, setDoc, onSnapshot, serverTimestamp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";

const cfg = window.VERA_FIREBASE_CONFIG || {};
const hasFirebaseWebKey = Boolean(cfg.apiKey && cfg.appId);

let db = null;
if (hasFirebaseWebKey) {
  const app = initializeApp(cfg);
  db = getFirestore(app, cfg.databaseId);
}

// Web Audio API synthesizer matching the Android app's iOS & Android chimes
function playChime(type = "ios_tri") {
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)();
    const notes = type === "ios_tri" ? [1046.5, 1318.5, 1568] : [784, 1174.66];
    notes.forEach((freq, i) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = "sine";
      osc.frequency.value = freq;
      gain.gain.setValueAtTime(0.001, ctx.currentTime + i * 0.11);
      gain.gain.exponentialRampToValueAtTime(0.18, ctx.currentTime + i * 0.11 + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + i * 0.11 + 0.42);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(ctx.currentTime + i * 0.11);
      osc.stop(ctx.currentTime + i * 0.11 + 0.45);
    });
  } catch {}
}

// Splash intro dismiss
const splash = document.getElementById("vnSplash");
setTimeout(() => splash.classList.add("hidden"), 2100);
splash.addEventListener("click", () => splash.classList.add("hidden"));

// QR Desktop Session Generator
let currentSessionId = "";
let unsubQr = null;
const qrCanvas = document.getElementById("qrCanvas");
const qrLabel = document.getElementById("qrSessionLabel");
const fbStatus = document.getElementById("firebaseStatus");

fbStatus.textContent = hasFirebaseWebKey
  ? `متصل بقاعدة البيانات: ${cfg.databaseId}`
  : "أضف apiKey و appId في web/firebase-config.js لتفعيل المزامنة السحابية الحية على GitHub Pages.";

async function generateQrSession() {
  if (unsubQr) { unsubQr(); unsubQr = null; }
  currentSessionId = "vn_" + Math.random().toString(36).slice(2, 12);
  const payload = `veranegm://qr-login/${currentSessionId}`;
  qrLabel.textContent = payload;
  if (window.QRCode && qrCanvas) {
    window.QRCode.toCanvas(qrCanvas, payload, { width: 210, margin: 1, color: { dark: "#060a14", light: "#ffffff" } });
  }
  if (db) {
    try {
      await setDoc(doc(db, "qrSessions", currentSessionId), {
        status: "PENDING",
        deviceName: "VERA NEGM Web Desktop",
        browser: navigator.userAgent.split(" ").slice(-1)[0] || "Browser",
        approxLocation: "Web Session",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      unsubQr = onSnapshot(doc(db, "qrSessions", currentSessionId), (snap) => {
        const d = snap.data();
        if (d && d.status === "APPROVED") enterApp({ uid: d.approvedBy, mode: "cloud" });
      });
    } catch (e) {
      fbStatus.textContent = "تأكد من تسجيل الدخول أو إعداد قواعد Firebase Web للجلسات.";
    }
  }
}

document.getElementById("refreshQrBtn").addEventListener("click", generateQrSession);
generateQrSession();

// Language toggle
document.getElementById("langToggleLogin").addEventListener("click", (e) => {
  const isRtl = document.documentElement.dir === "rtl";
  document.documentElement.dir = isRtl ? "ltr" : "rtl";
  document.documentElement.lang = isRtl ? "en" : "ar";
  e.target.textContent = isRtl ? "العربية" : "English";
});

// Simple client state
const state = {
  view: "chats",
  conversations: [{ id: "c1", title: "مفكرة VERA NEGM", last: "جاهز للمراسلة والروابط الذكية", messages: [] }],
  activeConv: "c1",
  posts: [],
  user: { name: "VERA Member", username: "negm_web", code: "VN-824691", verified: false },
};

function enterApp(session) {
  playChime("ios_tri");
  document.getElementById("loginScreen").classList.add("hidden");
  document.getElementById("appShell").classList.remove("hidden");
  renderSidebar();
  renderMain();
}

document.getElementById("openDemoBtn").addEventListener("click", () => enterApp({ mode: "local" }));

document.querySelectorAll(".nav-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".nav-btn").forEach((b) => b.classList.remove("active"));
    btn.classList.add("active");
    state.view = btn.dataset.view;
    renderMain();
  });
});

document.getElementById("newConvBtn").addEventListener("click", () => {
  const title = prompt("اسم المحادثة الجديدة:");
  if (!title) return;
  const id = "c_" + Date.now();
  state.conversations.unshift({ id, title, last: "محادثة جديدة", messages: [] });
  state.activeConv = id;
  renderSidebar();
  renderMain();
});

function renderSidebar() {
  const el = document.getElementById("convList");
  el.innerHTML = "";
  state.conversations.forEach((c) => {
    const div = document.createElement("div");
    div.className = "card";
    div.style.cursor = "pointer";
    div.style.padding = "12px";
    const h = document.createElement("div");
    h.style.fontWeight = "700";
    h.textContent = c.title;
    const p = document.createElement("div");
    p.className = "muted";
    p.textContent = c.last;
    div.append(h, p);
    div.onclick = () => { state.activeConv = c.id; state.view = "chats"; renderMain(); };
    el.appendChild(div);
  });
}

function renderMain() {
  const pane = document.getElementById("mainPane");
  pane.innerHTML = "";

  if (state.view === "chats") {
    const conv = state.conversations.find((c) => c.id === state.activeConv) || state.conversations[0];
    const header = document.createElement("div");
    header.className = "card between";
    const titleEl = document.createElement("h2");
    titleEl.textContent = conv.title;
    const note = document.createElement("span");
    note.className = "muted";
    note.textContent = hasFirebaseWebKey ? "Firebase Ready" : "وضع محلي";
    header.append(titleEl, note);

    const list = document.createElement("div");
    list.className = "card";
    list.style.flex = "1";
    list.style.display = "flex";
    list.style.flexDirection = "column";
    list.style.gap = "10px";
    list.style.minHeight = "300px";
    if (!conv.messages.length) {
      const empty = document.createElement("p");
      empty.className = "muted";
      empty.textContent = "لا توجد رسائل بعد. اكتب رسالتك الأولى أو الصق رابط https://veranegm.app/...";
      list.appendChild(empty);
    } else {
      conv.messages.forEach((m) => {
        const b = document.createElement("div");
        b.className = "card";
        b.style.alignSelf = "flex-start";
        b.textContent = m;
        list.appendChild(b);
      });
    }

    const composer = document.createElement("div");
    composer.className = "row";
    const inp = document.createElement("input");
    inp.className = "input";
    inp.placeholder = "اكتب رسالة...";
    const send = document.createElement("button");
    send.className = "btn";
    send.textContent = "إرسال";
    send.onclick = () => {
      const val = inp.value.trim();
      if (!val) return;
      conv.messages.push(val);
      conv.last = val.slice(0, 40);
      playChime("ios_tri");
      renderSidebar();
      renderMain();
    };
    composer.append(inp, send);
    pane.append(header, list, composer);
  } else if (state.view === "feed") {
    const box = document.createElement("div");
    box.className = "card";
    const h = document.createElement("h2");
    h.textContent = "VERA FEED";
    const p = document.createElement("p");
    p.className = "muted";
    p.textContent = "انشر الصور والفيديوهات والمنشورات مع بطاقات مشاركة الروابط الذكية.";
    const ta = document.createElement("input");
    ta.className = "input";
    ta.style.marginTop = "12px";
    ta.placeholder = "اكتب منشورك هنا...";
    const pub = document.createElement("button");
    pub.className = "btn";
    pub.style.marginTop = "10px";
    pub.textContent = "نشر";
    pub.onclick = () => {
      if (!ta.value.trim()) return;
      state.posts.unshift(ta.value.trim());
      renderMain();
    };
    box.append(h, p, ta, pub);
    pane.appendChild(box);

    state.posts.forEach((post) => {
      const c = document.createElement("div");
      c.className = "card";
      const author = document.createElement("div");
      author.innerHTML = "";
      const aName = document.createElement("strong");
      aName.textContent = state.user.name + " ";
      const aHandle = document.createElement("span");
      aHandle.className = "muted mono";
      aHandle.textContent = "@" + state.user.username;
      author.append(aName, aHandle);
      const body = document.createElement("p");
      body.style.marginTop = "8px";
      body.textContent = post;
      c.append(author, body);
      pane.appendChild(c);
    });
  } else if (state.view === "profile") {
    const card = document.createElement("div");
    card.className = "card";
    const h = document.createElement("h2");
    h.textContent = state.user.name;
    const u = document.createElement("p");
    u.className = "mono";
    u.style.color = "var(--vn-accent)";
    u.textContent = `@${state.user.username} • ${state.user.code}`;
    card.append(h, u);
    pane.appendChild(card);
  } else if (state.view === "devices") {
    const card = document.createElement("div");
    card.className = "card";
    const h = document.createElement("h2");
    h.textContent = "الأجهزة المرتبطة (QR Sessions)";
    const p = document.createElement("p");
    p.className = "muted";
    p.textContent = `الجلسة الحالية: ${currentSessionId}`;
    card.append(h, p);
    pane.appendChild(card);
  } else {
    const card = document.createElement("div");
    card.className = "card";
    card.style.display = "flex";
    card.style.flexDirection = "column";
    card.style.gap = "10px";
    const h = document.createElement("h2");
    h.textContent = "استوديو المظهر والأصوات";
    const b1 = document.createElement("button");
    b1.className = "btn-outline";
    b1.textContent = "تبديل Electric Cyan / Crimson VN";
    b1.onclick = () => document.body.classList.toggle("theme-crimson");
    const b2 = document.createElement("button");
    b2.className = "btn-outline";
    b2.textContent = "تبديل الوضع الداكن / الفاتح";
    b2.onclick = () => document.body.classList.toggle("theme-light");
    const b3 = document.createElement("button");
    b3.className = "btn";
    b3.textContent = "تجربة نغمة iOS Tri-Tone";
    b3.onclick = () => playChime("ios_tri");
    const b4 = document.createElement("button");
    b4.className = "btn-outline";
    b4.textContent = "تجربة نغمة Android Horizon";
    b4.onclick = () => playChime("android_horizon");
    card.append(h, b1, b2, b3, b4);
    pane.appendChild(card);
  }
}
