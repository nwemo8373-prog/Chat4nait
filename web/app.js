import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  onAuthStateChanged,
  signOut,
} from "https://www.gstatic.com/firebasejs/11.6.0/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  setDoc,
  deleteDoc,
  addDoc,
  updateDoc,
  onSnapshot,
  query,
  where,
  orderBy,
  limit,
  serverTimestamp,
  increment,
  runTransaction,
} from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";

const OWNER_ADMIN_EMAILS = ["njma6797@gmail.com", "nwemo8373@gmail.com"];
const cfg = window.VERA_FIREBASE_CONFIG || {};
const hasFirebaseConfig = Boolean(cfg.apiKey && cfg.projectId && cfg.authDomain);

let app = null;
let auth = null;
let db = null;

if (hasFirebaseConfig) {
  app = initializeApp(cfg);
  auth = getAuth(app);
  db = getFirestore(app, cfg.databaseId);
}

// --- Luxury Interactive Spotlight Tracking ---
document.addEventListener("pointermove", (e) => {
  const card = e.target.closest(".card, .login-card");
  if (!card) return;
  const r = card.getBoundingClientRect();
  card.style.setProperty("--mx", `${e.clientX - r.left}px`);
  card.style.setProperty("--my", `${e.clientY - r.top}px`);
});

// --- Toast Notification ---
const toastEl = document.getElementById("vnToast");
let toastTimer = null;
function showToast(msg) {
  if (!toastEl || !msg) return;
  toastEl.textContent = msg;
  toastEl.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.remove("show"), 3400);
}

// --- Duration Formatter (mm:ss) ---
function fmtDur(sec) {
  const s = Math.max(0, Math.floor(sec || 0));
  const m = Math.floor(s / 60);
  const r = s % 60;
  return `${m}:${String(r).padStart(2, "0")}`;
}

// --- Web Audio API synthesizer matching Android chimes & subtle message SFX ---
let messageSoundsEnabled = localStorage.getItem("vn_msg_sounds") !== "false";
let sharedAudioCtx = null;

function getSharedAudioCtx() {
  try {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    if (!Ctx) return null;
    if (!sharedAudioCtx) sharedAudioCtx = new Ctx();
    if (sharedAudioCtx.state === "suspended") sharedAudioCtx.resume().catch(() => {});
    return sharedAudioCtx;
  } catch {
    return null;
  }
}

function playMessageSound(kind = "sent", force = false) {
  if (!force && !messageSoundsEnabled) return;
  const ctx = getSharedAudioCtx();
  if (!ctx) return;
  try {
    const now = ctx.currentTime;
    if (kind === "sent") {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = "sine";
      osc.frequency.setValueAtTime(520, now);
      osc.frequency.exponentialRampToValueAtTime(920, now + 0.068);
      gain.gain.setValueAtTime(0.0005, now);
      gain.gain.linearRampToValueAtTime(0.09, now + 0.008);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.085);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(now);
      osc.stop(now + 0.095);
    } else {
      [784, 1174.66].forEach((freq, i) => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        const start = now + i * 0.055;
        osc.type = "sine";
        osc.frequency.setValueAtTime(freq, start);
        gain.gain.setValueAtTime(0.0005, start);
        gain.gain.linearRampToValueAtTime(0.075, start + 0.008);
        gain.gain.exponentialRampToValueAtTime(0.0001, start + 0.17);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(start);
        osc.stop(start + 0.185);
      });
    }
  } catch {}
}

function playChime(type = "ios_tri") {
  const ctx = getSharedAudioCtx();
  if (!ctx) return;
  try {
    const notes = type === "ios_tri" ? [1046.5, 1318.5, 1568] : [784, 1174.66];
    notes.forEach((freq, i) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = "sine";
      osc.frequency.value = freq;
      gain.gain.setValueAtTime(0.001, ctx.currentTime + i * 0.11);
      gain.gain.exponentialRampToValueAtTime(0.16, ctx.currentTime + i * 0.11 + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + i * 0.11 + 0.42);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(ctx.currentTime + i * 0.11);
      osc.stop(ctx.currentTime + i * 0.11 + 0.45);
    });
  } catch {}
}

// --- Splash intro dismiss ---
const splash = document.getElementById("vnSplash");
setTimeout(() => splash?.classList.add("hidden"), 1900);
splash?.addEventListener("click", () => splash.classList.add("hidden"));

// --- Elements ---
const statusDot = document.getElementById("statusDot");
const fbStatus = document.getElementById("firebaseStatus");
const authError = document.getElementById("authError");
const googleBtn = document.getElementById("googleSignInBtn");
const qrCanvas = document.getElementById("qrCanvas");
const qrLabel = document.getElementById("qrSessionLabel");

function setStatus(ok, text) {
  fbStatus.textContent = text;
  statusDot.classList.toggle("warn", !ok);
}

if (hasFirebaseConfig) {
  setStatus(true, `متصل مباشرة بمشروع Firebase: ${cfg.projectId}`);
  googleBtn.disabled = false;
} else {
  setStatus(false, "إعدادات Firebase غير مكتملة داخل web/firebase-config.js.");
  googleBtn.disabled = true;
}

// --- Self-contained QR Code Generator (Always renders offline & online) ---
let currentSessionId = "";
function generateQrSession() {
  currentSessionId = "vn_" + Math.random().toString(36).slice(2, 12);
  const payload = `veranegm://qr-login/${currentSessionId}`;
  qrLabel.textContent = payload;
  if (window.VERA_QR && qrCanvas) {
    try {
      window.VERA_QR.toCanvas(qrCanvas, payload, {
        width: 210,
        margin: 4,
        color: { dark: "#060a14", light: "#ffffff" },
      });
    } catch (e) {
      console.error("QR render error", e);
    }
  }
}
document.getElementById("refreshQrBtn").addEventListener("click", () => {
  generateQrSession();
  showToast("تم تجديد رمز QR المؤقت");
});
generateQrSession();

// --- Language toggle ---
document.getElementById("langToggleLogin").addEventListener("click", (e) => {
  const isRtl = document.documentElement.dir === "rtl";
  document.documentElement.dir = isRtl ? "ltr" : "rtl";
  document.documentElement.lang = isRtl ? "en" : "ar";
  e.target.textContent = isRtl ? "العربية" : "English";
  showToast(isRtl ? "Switched to English (LTR)" : "تم التحويل إلى العربية (RTL)");
});

// --- Real Google Sign-In (Popup + Redirect Fallback for Mobile Chrome) ---
function showAuthError(err) {
  const code = err?.code || "";
  if (code === "auth/unauthorized-domain") {
    authError.textContent = `أضف النطاق (${window.location.hostname}) داخل Firebase Console ← Authentication ← Settings ← Authorized domains لتفعيل الدخول.`;
  } else if (code === "auth/popup-closed-by-user") {
    authError.textContent = "تم إغلاق نافذة تسجيل دخول Google قبل الإكمال.";
  } else if (code === "auth/operation-not-allowed") {
    authError.textContent = "يرجى تفعيل مزوّد Google في Firebase Console ← Authentication ← Sign-in method.";
  } else {
    authError.textContent = err?.message || "تعذر تسجيل الدخول عبر Google.";
  }
  authError.classList.remove("hidden");
}

if (auth) {
  getRedirectResult(auth).catch((err) => {
    if (err && err.code !== "auth/null-user") showAuthError(err);
  });
}

googleBtn.addEventListener("click", async () => {
  if (!auth) return;
  authError.classList.add("hidden");
  googleBtn.disabled = true;
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });
  try {
    await signInWithPopup(auth, provider);
    playChime("ios_tri");
  } catch (err) {
    const code = err?.code || "";
    if (
      code === "auth/popup-blocked" ||
      code === "auth/operation-not-supported-in-this-environment"
    ) {
      try {
        await signInWithRedirect(auth, provider);
        return;
      } catch (redirectErr) {
        showAuthError(redirectErr);
      }
    } else {
      showAuthError(err);
    }
  } finally {
    googleBtn.disabled = false;
  }
});

// --- Authenticated State + Voice Recording & Playback State ---
const state = {
  view: "chats",
  uid: null,
  isAdmin: false,
  profile: null,
  conversations: [],
  activeConvId: null,
  messages: [],
  suggestedUsers: [],
  followingIds: new Set(),
  posts: [],
  searchQuery: "",
  // Voice recorder
  isRecording: false,
  isPaused: false,
  recSeconds: 0,
  recPeaks: [],
  // Voice playback
  playingMsgId: null,
  playbackProgress: {},
  playbackSpeed: 1,
};

// Local voice audio cache keyed by message ID (for immediate instant playback)
const voiceBlobMap = new Map();
const voicePeaksMap = new Map();
let activeAudio = null;
let mediaRecorder = null;
let audioStream = null;
let audioCtx = null;
let analyser = null;
let recChunks = [];
let recTimer = null;
let waveRaf = null;

function stopPlayback() {
  if (activeAudio) {
    activeAudio.pause();
    activeAudio = null;
  }
  state.playingMsgId = null;
}

function stopRecResources() {
  clearInterval(recTimer);
  recTimer = null;
  cancelAnimationFrame(waveRaf);
  waveRaf = null;
  if (audioStream) {
    audioStream.getTracks().forEach((t) => t.stop());
    audioStream = null;
  }
  if (audioCtx) {
    audioCtx.close().catch(() => {});
    audioCtx = null;
  }
  analyser = null;
  mediaRecorder = null;
}

function drawLiveWave() {
  const canvas = document.getElementById("liveWaveCanvas");
  if (!canvas || !analyser) return;
  const ctx = canvas.getContext("2d");
  const w = canvas.width;
  const h = canvas.height;
  const bins = new Uint8Array(analyser.frequencyBinCount);

  const tick = () => {
    if (!state.isRecording || !analyser) return;
    waveRaf = requestAnimationFrame(tick);
    if (state.isPaused) return;
    analyser.getByteFrequencyData(bins);
    let sum = 0;
    for (let i = 0; i < Math.min(32, bins.length); i++) sum += bins[i];
    const amp = Math.min(1, Math.max(0.14, sum / (32 * 180)));
    state.recPeaks.push(amp);
    if (state.recPeaks.length > 44) state.recPeaks.shift();

    ctx.clearRect(0, 0, w, h);
    const barCount = Math.min(36, state.recPeaks.length);
    const barW = Math.max(3, w / 36 - 2);
    const accent = getComputedStyle(document.body).getPropertyValue("--vn-accent").trim() || "#00e5ff";
    ctx.fillStyle = accent;
    for (let i = 0; i < barCount; i++) {
      const val = state.recPeaks[state.recPeaks.length - barCount + i] || 0.15;
      const bh = Math.max(4, val * (h - 6));
      const x = i * (barW + 2);
      const y = (h - bh) / 2;
      ctx.beginPath();
      if (ctx.roundRect) ctx.roundRect(x, y, barW, bh, 3);
      else ctx.rect(x, y, barW, bh);
      ctx.fill();
    }
  };
  tick();
}

async function startVoiceRecording() {
  if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
    showToast("المتصفح لا يدعم تسجيل الصوت أو الصفحة ليست HTTPS.");
    return;
  }
  stopPlayback();
  try {
    audioStream = await navigator.mediaDevices.getUserMedia({ audio: true });
    recChunks = [];
    state.recPeaks = [];
    state.recSeconds = 0;
    state.isPaused = false;
    state.isRecording = true;

    mediaRecorder = new MediaRecorder(audioStream);
    mediaRecorder.ondataavailable = (e) => {
      if (e.data && e.data.size > 0) recChunks.push(e.data);
    };
    mediaRecorder.start(200);

    audioCtx = new (window.AudioContext || window.webkitAudioContext)();
    const src = audioCtx.createMediaStreamSource(audioStream);
    analyser = audioCtx.createAnalyser();
    analyser.fftSize = 128;
    src.connect(analyser);

    recTimer = setInterval(() => {
      if (!state.isPaused) {
        state.recSeconds += 1;
        const lbl = document.getElementById("recTimerLabel");
        if (lbl) lbl.textContent = fmtDur(state.recSeconds);
      }
    }, 1000);

    renderMain();
    requestAnimationFrame(drawLiveWave);
  } catch {
    state.isRecording = false;
    stopRecResources();
    showToast("يرجى السماح بصلاحية الميكروفون لتسجيل رسالة صوتية.");
  }
}

function togglePauseRecording() {
  if (!mediaRecorder) return;
  if (state.isPaused) {
    mediaRecorder.resume?.();
    state.isPaused = false;
  } else {
    mediaRecorder.pause?.();
    state.isPaused = true;
  }
  renderMain();
  if (!state.isPaused) requestAnimationFrame(drawLiveWave);
}

function cancelVoiceRecording() {
  try { mediaRecorder?.stop(); } catch {}
  recChunks = [];
  state.isRecording = false;
  state.isPaused = false;
  state.recSeconds = 0;
  stopRecResources();
  renderMain();
  showToast("تم إلغاء التسجيل الصوتي");
}

function sendVoiceRecording() {
  const conv = state.conversations.find((c) => c.id === state.activeConvId);
  if (!mediaRecorder || !conv || !db || !state.uid) {
    cancelVoiceRecording();
    return;
  }
  const duration = Math.max(1, state.recSeconds);
  const peaksSnapshot = state.recPeaks.length
    ? state.recPeaks.slice(-24)
    : [0.35, 0.7, 0.45, 0.9, 0.55, 0.8, 0.4, 0.75, 0.6, 0.85, 0.5, 0.72];

  const recorder = mediaRecorder;
  recorder.onstop = async () => {
    const blob = new Blob(recChunks, { type: recorder.mimeType || "audio/webm" });
    const url = URL.createObjectURL(blob);
    recChunks = [];
    state.isRecording = false;
    state.isPaused = false;
    state.recSeconds = 0;
    stopRecResources();

    try {
      const msgRef = await addDoc(collection(db, "conversations", conv.id, "messages"), {
        conversationId: conv.id,
        senderId: state.uid,
        memberUids: conv.memberUids || [state.uid],
        type: "VOICE",
        text: "رسالة صوتية",
        voiceDurationSec: duration,
        pinned: false,
        edited: false,
        deleted: false,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      voiceBlobMap.set(msgRef.id, url);
      voicePeaksMap.set(msgRef.id, peaksSnapshot);
      await updateDoc(doc(db, "conversations", conv.id), {
        lastMessage: `رسالة صوتية (${fmtDur(duration)})`,
        lastSenderId: state.uid,
        updatedAt: serverTimestamp(),
      });
      playMessageSound("sent");
      showToast("تم إرسال الرسالة الصوتية");
    } catch (err) {
      showToast(err?.message || "تعذر إرسال الرسالة الصوتية");
    }
    renderMain();
  };
  recorder.stop();
}

function togglePlayVoiceMessage(msgId, seekRatio = null) {
  const url = voiceBlobMap.get(msgId);
  if (!url) {
    showToast("التسجيل الصوتي محفوظ على الجهاز المُرسِل فقط حالياً (اربط Cloud Storage/R2 للبث عبر الأجهزة).");
    return;
  }
  if (state.playingMsgId === msgId && activeAudio && seekRatio === null) {
    stopPlayback();
    renderMain();
    return;
  }
  if (state.playingMsgId !== msgId || !activeAudio) {
    stopPlayback();
    activeAudio = new Audio(url);
    activeAudio.playbackRate = state.playbackSpeed;
    state.playingMsgId = msgId;
    activeAudio.addEventListener("timeupdate", () => {
      if (!activeAudio || !activeAudio.duration) return;
      state.playbackProgress[msgId] = activeAudio.currentTime / activeAudio.duration;
      updateWaveProgressDom(msgId, state.playbackProgress[msgId]);
    });
    activeAudio.addEventListener("ended", () => {
      state.playbackProgress[msgId] = 0;
      stopPlayback();
      renderMain();
    });
  }
  if (seekRatio !== null && activeAudio.duration) {
    activeAudio.currentTime = Math.max(0, Math.min(1, seekRatio)) * activeAudio.duration;
    state.playbackProgress[msgId] = seekRatio;
    updateWaveProgressDom(msgId, seekRatio);
  }
  activeAudio.play().catch(() => showToast("تعذر تشغيل الملف الصوتي"));
  renderMain();
}

function updateWaveProgressDom(msgId, ratio) {
  const container = document.querySelector(`[data-wave-id="${msgId}"]`);
  if (!container) return;
  const bars = container.querySelectorAll(".voice-wave-bar");
  const activeCount = Math.round(ratio * bars.length);
  bars.forEach((b, i) => b.classList.toggle("played", i < activeCount));
}

function cyclePlaybackSpeed() {
  state.playbackSpeed = state.playbackSpeed === 1 ? 1.5 : state.playbackSpeed === 1.5 ? 2 : 1;
  if (activeAudio) activeAudio.playbackRate = state.playbackSpeed;
  renderMain();
}

// --- Firestore Subscriptions ---
const unsubs = [];
let unsubMessages = null;

function clearSubs() {
  unsubs.forEach((fn) => fn());
  unsubs.length = 0;
  if (unsubMessages) { unsubMessages(); unsubMessages = null; }
}

function makeUserCode() {
  return `VN-${Math.floor(100000 + Math.random() * 900000)}`;
}

function sanitizeHandle(raw) {
  return (raw || "vera_user").toLowerCase().replace(/[^a-z0-9_.]/g, "").slice(0, 28) || "vera_user";
}

async function ensureUserProfile(user) {
  const ref = doc(db, "users", user.uid);
  const snap = await getDoc(ref);
  if (snap.exists()) return { id: snap.id, ...snap.data() };

  const baseHandle = sanitizeHandle((user.email || "user").split("@")[0]).replace(/\./g, "_").slice(0, 15) || "vera";
  const username = `${baseHandle}_${user.uid.slice(0, 4).toLowerCase()}`;
  const qrToken = crypto.randomUUID().replace(/-/g, "").slice(0, 20);

  for (let attempt = 0; attempt < 5; attempt++) {
    const userCode = makeUserCode();
    try {
      const created = await runTransaction(db, async (tx) => {
        const uRef = doc(db, "usernames", username);
        const cRef = doc(db, "userCodes", userCode);
        const pRef = doc(db, "users", user.uid, "private", "account");

        const existingU = await tx.get(uRef);
        if (existingU.exists() && existingU.data()?.ownerId !== user.uid) {
          throw new Error("USERNAME_TAKEN");
        }
        const existingC = await tx.get(cRef);
        if (existingC.exists()) {
          throw new Error("CODE_COLLISION");
        }

        const profile = {
          ownerId: user.uid,
          displayName: (user.displayName || baseHandle).slice(0, 80),
          username,
          userCode,
          bio: "",
          avatarUrl: (user.photoURL || "").slice(0, 500),
          coverUrl: "",
          verified: false,
          qrToken,
          socialLinks: [],
          followersCount: 0,
          followingCount: 0,
          postsCount: 0,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        };
        tx.set(uRef, { ownerId: user.uid, username, createdAt: serverTimestamp() });
        tx.set(cRef, { ownerId: user.uid, userCode, createdAt: serverTimestamp() });
        tx.set(ref, profile);
        tx.set(pRef, {
          ownerId: user.uid,
          email: user.email || "",
          phone: user.phoneNumber || "",
          accountStatus: "ACTIVE",
          quietHoursEnabled: false,
          hideMessagePreview: false,
          updatedAt: serverTimestamp(),
        });
        return { id: user.uid, ...profile };
      });
      return created;
    } catch (e) {
      if (e.message === "CODE_COLLISION") continue;
      throw e;
    }
  }
  throw new Error("تعذر حجز كود VN فريد، حاول مرة أخرى.");
}

function showBrowserNotification(title, body) {
  if (!("Notification" in window) || Notification.permission !== "granted") return;
  try {
    new Notification(title, {
      body: (body || "").slice(0, 140),
      icon: "./assets/vn-icon-cyan.png",
    });
  } catch {}
}

function subscribeAll(uid) {
  clearSubs();
  unsubs.push(
    onSnapshot(query(collection(db, "users"), orderBy("createdAt", "desc"), limit(30)), (snap) => {
      state.suggestedUsers = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .filter((u) => u.ownerId && u.ownerId !== uid);
      if (state.view === "people" || state.view === "chats") renderMain();
    })
  );
  unsubs.push(
    onSnapshot(collection(db, "users", uid, "following"), (snap) => {
      state.followingIds = new Set(snap.docs.map((d) => d.id));
      if (state.view === "people" || state.view === "chats") renderMain();
    })
  );
  unsubs.push(
    onSnapshot(query(collection(db, "conversations"), where("memberUids", "array-contains", uid)), (snap) => {
      state.conversations = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0));
      if (!state.activeConvId && state.conversations.length) {
        selectConversation(state.conversations[0].id);
      }
      renderSidebar();
      if (state.view === "chats") renderMain();
    })
  );
  unsubs.push(
    onSnapshot(query(collection(db, "posts"), where("visibility", "==", "PUBLIC")), (snap) => {
      state.posts = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      if (state.view === "feed") renderMain();
    })
  );
}

const seenMsgIdsByConv = new Map();
const loadedConvs = new Set();

function selectConversation(convId) {
  state.activeConvId = convId;
  stopPlayback();
  if (unsubMessages) { unsubMessages(); unsubMessages = null; }
  if (!db || !state.uid) return;
  unsubMessages = onSnapshot(
    query(collection(db, "conversations", convId, "messages"), where("memberUids", "array-contains", state.uid)),
    (snap) => {
      const docs = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (a.createdAt?.seconds || 0) - (b.createdAt?.seconds || 0));
      const prevIds = seenMsgIdsByConv.get(convId) || new Set();
      if (loadedConvs.has(convId)) {
        const incoming = docs.filter((m) => !prevIds.has(m.id) && m.senderId && m.senderId !== state.uid);
        if (incoming.length) {
          playMessageSound("received");
          const last = incoming[incoming.length - 1];
          const conv = state.conversations.find((c) => c.id === convId);
          showBrowserNotification(conv?.title || "VERA NEGM", last.type === "VOICE" ? "رسالة صوتية جديدة" : last.text);
        }
      } else {
        loadedConvs.add(convId);
      }
      seenMsgIdsByConv.set(convId, new Set(docs.map((m) => m.id)));
      state.messages = docs;
      if (state.view === "chats") renderMain();
    }
  );
}

if (auth) {
  onAuthStateChanged(auth, async (user) => {
    if (!user) {
      clearSubs();
      stopPlayback();
      stopRecResources();
      state.uid = null;
      state.profile = null;
      state.isAdmin = false;
      document.getElementById("loginScreen").classList.remove("hidden");
      document.getElementById("appShell").classList.add("hidden");
      return;
    }
    state.uid = user.uid;
    state.isAdmin = Boolean(user.emailVerified && OWNER_ADMIN_EMAILS.includes((user.email || "").toLowerCase()));
    try {
      state.profile = await ensureUserProfile(user);
      document.getElementById("loginScreen").classList.add("hidden");
      document.getElementById("appShell").classList.remove("hidden");
      subscribeAll(user.uid);
      renderSidebar();
      renderMain();
      showToast(`أهلاً بك، ${state.profile.displayName}`);
    } catch (e) {
      showAuthError(e);
    }
  });
}

// --- Navigation & Modal ---
document.querySelectorAll(".nav-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".nav-btn").forEach((b) => b.classList.remove("active"));
    btn.classList.add("active");
    state.view = btn.dataset.view;
    renderMain();
  });
});

document.getElementById("chatSearch").addEventListener("input", (e) => {
  state.searchQuery = e.target.value.trim().toLowerCase();
  renderSidebar();
  if (state.view === "people") renderMain();
});

const modalEl = document.getElementById("vnModal");
const modalInput = document.getElementById("modalInput");
document.getElementById("newConvBtn").addEventListener("click", () => {
  modalInput.value = "";
  modalEl.classList.remove("hidden");
  modalInput.focus();
});
document.getElementById("modalCancel").addEventListener("click", () => modalEl.classList.add("hidden"));
document.getElementById("modalConfirm").addEventListener("click", async () => {
  const title = modalInput.value.trim();
  if (!title || !db || !state.uid) return;
  modalEl.classList.add("hidden");
  const ref = await addDoc(collection(db, "conversations"), {
    memberUids: [state.uid],
    title: title.slice(0, 80),
    groupChat: false,
    lastMessage: "بدأت المحادثة",
    lastSenderId: state.uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  selectConversation(ref.id);
  state.view = "chats";
  showToast("تم إنشاء المحادثة بنجاح");
});

// --- Social Actions ---
async function toggleFriend(person) {
  if (!db || !state.uid || !state.profile) return;
  const followRef = doc(db, "users", state.uid, "following", person.ownerId);
  try {
    if (state.followingIds.has(person.ownerId)) {
      await deleteDoc(followRef);
      showToast(`تمت إزالة ${person.displayName} من الأصدقاء`);
    } else {
      await setDoc(followRef, {
        ownerId: state.uid,
        targetUid: person.ownerId,
        targetDisplayName: (person.displayName || "").slice(0, 80),
        targetUsername: (person.username || "").slice(0, 32),
        createdAt: serverTimestamp(),
      });
      await addDoc(collection(db, "users", person.ownerId, "notifications"), {
        ownerId: person.ownerId,
        type: "FOLLOW",
        title: "طلب إضافة صديق جديد",
        body: `${state.profile.displayName} (@${state.profile.username}) أضافك إلى قائمة الأصدقاء`,
        actorUid: state.uid,
        actorName: state.profile.displayName,
        actorVerified: Boolean(state.profile.verified),
        targetId: state.uid,
        read: false,
        createdAt: serverTimestamp(),
      });
      playChime("ios_tri");
      showToast(`تمت إضافة ${person.displayName} إلى الأصدقاء`);
    }
  } catch (e) {
    showToast(e?.message || "تعذر تحديث قائمة الأصدقاء");
  }
}

async function openDirectChatWith(person) {
  if (!db || !state.uid) return;
  const existing = state.conversations.find((c) => !c.groupChat && (c.memberUids || []).includes(person.ownerId));
  if (existing) {
    selectConversation(existing.id);
  } else {
    const ref = await addDoc(collection(db, "conversations"), {
      memberUids: [state.uid, person.ownerId],
      title: (person.displayName || "محادثة").slice(0, 80),
      groupChat: false,
      lastMessage: "بدأت المحادثة",
      lastSenderId: state.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    selectConversation(ref.id);
  }
  state.view = "chats";
  document.querySelectorAll(".nav-btn").forEach((b) => b.classList.toggle("active", b.dataset.view === "chats"));
  renderMain();
}

// --- Renderers ---
function renderSidebar() {
  const el = document.getElementById("convList");
  el.innerHTML = "";
  const list = state.conversations.filter((c) =>
    !state.searchQuery ||
    (c.title || "").toLowerCase().includes(state.searchQuery) ||
    (c.lastMessage || "").toLowerCase().includes(state.searchQuery)
  );
  if (!list.length) {
    const empty = document.createElement("p");
    empty.className = "muted";
    empty.textContent = "لا توجد محادثات بعد. اضغط + أو اختر صديقاً من اقتراحات الأصدقاء.";
    el.appendChild(empty);
    return;
  }
  list.forEach((c, i) => {
    const div = document.createElement("div");
    div.className = "card card-interactive reveal";
    div.style.setProperty("--delay", `${i * 45}ms`);
    div.style.padding = "12px";
    if (c.id === state.activeConvId) div.style.borderColor = "var(--vn-border-strong)";
    const h = document.createElement("div");
    h.style.fontWeight = "700";
    h.textContent = c.title || "VERA Chat";
    const p = document.createElement("div");
    p.className = "muted";
    p.textContent = c.lastMessage || "";
    div.append(h, p);
    div.onclick = () => {
      selectConversation(c.id);
      state.view = "chats";
      renderMain();
    };
    el.appendChild(div);
  });
}

function buildPersonCard(person, idx) {
  const card = document.createElement("div");
  card.className = "card card-interactive person-card reveal";
  card.style.setProperty("--delay", `${Math.min(idx * 55, 360)}ms`);

  const av = document.createElement("div");
  av.className = "avatar";
  av.textContent = (person.displayName || "V").slice(0, 1).toUpperCase();

  const nameRow = document.createElement("div");
  nameRow.className = "row";
  nameRow.style.justifyContent = "center";
  const name = document.createElement("strong");
  name.textContent = person.displayName || "VERA User";
  nameRow.appendChild(name);
  if (person.verified) {
    const v = document.createElement("span");
    v.className = "badge-verified";
    v.textContent = "✓";
    nameRow.appendChild(v);
  }

  const handle = document.createElement("div");
  handle.className = "muted mono";
  handle.textContent = `@${person.username || "member"}`;

  const code = document.createElement("div");
  code.className = "mono";
  code.style.cssText = "color:var(--vn-accent);font-size:12px;";
  code.textContent = person.userCode || "";

  const actions = document.createElement("div");
  actions.className = "row";
  actions.style.width = "100%";

  const isAdded = state.followingIds.has(person.ownerId);
  const addBtn = document.createElement("button");
  addBtn.className = isAdded ? "btn-outline" : "btn";
  addBtn.style.flex = "1";
  addBtn.textContent = isAdded ? "صديق ✓" : "إضافة صديق";
  addBtn.onclick = (e) => { e.stopPropagation(); toggleFriend(person); };

  const msgBtn = document.createElement("button");
  msgBtn.className = "btn-outline";
  msgBtn.innerHTML = `<span class="material-symbols-rounded">chat_bubble</span>`;
  msgBtn.title = "مراسلة";
  msgBtn.setAttribute("aria-label", "مراسلة");
  msgBtn.onclick = (e) => { e.stopPropagation(); openDirectChatWith(person); };

  actions.append(addBtn, msgBtn);
  card.append(av, nameRow, handle, code, actions);
  return card;
}

function buildVoiceBubble(m) {
  const wrap = document.createElement("div");
  wrap.className = "voice-bubble";

  const isPlaying = state.playingMsgId === m.id;
  const playBtn = document.createElement("button");
  playBtn.className = "voice-play-btn";
  playBtn.title = isPlaying ? "إيقاف مؤقت" : "تشغيل الرسالة الصوتية";
  playBtn.setAttribute("aria-label", playBtn.title);
  playBtn.innerHTML = `<span class="material-symbols-rounded">${isPlaying ? "pause" : "play_arrow"}</span>`;
  playBtn.onclick = () => togglePlayVoiceMessage(m.id);

  const peaks = voicePeaksMap.get(m.id) || [
    0.35, 0.72, 0.48, 0.92, 0.6, 0.84, 0.38, 0.76, 0.56, 0.88, 0.42, 0.66, 0.54, 0.78, 0.36, 0.62,
  ];
  const progress = state.playbackProgress[m.id] || 0;
  const barsWrap = document.createElement("div");
  barsWrap.className = "voice-wave-bars";
  barsWrap.setAttribute("data-wave-id", m.id);
  const activeCount = Math.round(progress * peaks.length);
  peaks.forEach((amp, i) => {
    const bar = document.createElement("div");
    bar.className = "voice-wave-bar" + (i < activeCount ? " played" : "");
    bar.style.height = `${Math.max(6, Math.round(amp * 30))}px`;
    barsWrap.appendChild(bar);
  });
  barsWrap.onclick = (e) => {
    const rect = barsWrap.getBoundingClientRect();
    const ratio = (e.clientX - rect.left) / Math.max(1, rect.width);
    togglePlayVoiceMessage(m.id, Math.max(0, Math.min(1, ratio)));
  };

  const dur = document.createElement("span");
  dur.className = "muted mono";
  dur.style.fontSize = "11px";
  dur.textContent = fmtDur(m.voiceDurationSec || 0);

  const spd = document.createElement("button");
  spd.className = "voice-speed-btn";
  spd.textContent = `${state.playbackSpeed}x`;
  spd.title = "سرعة التشغيل";
  spd.onclick = cyclePlaybackSpeed;

  wrap.append(playBtn, barsWrap, dur, spd);
  return wrap;
}

function renderMain() {
  const pane = document.getElementById("mainPane");
  pane.innerHTML = "";

  if (state.view === "people") {
    const header = document.createElement("div");
    header.className = "card between reveal";
    const h = document.createElement("h2");
    h.textContent = "اقتراحات إضافة الأصدقاء";
    const count = document.createElement("span");
    count.className = "mono muted";
    count.textContent = `${state.suggestedUsers.length} حساب حقيقي`;
    header.append(h, count);
    pane.appendChild(header);

    const list = state.suggestedUsers.filter((u) =>
      !state.searchQuery ||
      (u.displayName || "").toLowerCase().includes(state.searchQuery) ||
      (u.username || "").toLowerCase().includes(state.searchQuery) ||
      (u.userCode || "").toLowerCase().includes(state.searchQuery)
    );
    if (!list.length) {
      const empty = document.createElement("div");
      empty.className = "card reveal";
      empty.innerHTML = "<p class='muted'>لا يوجد أعضاء آخرون مسجلون حتى الآن. شارك رمز حسابك VN ليضيفك أصدقاؤك!</p>";
      pane.appendChild(empty);
      return;
    }
    const grid = document.createElement("div");
    grid.className = "people-grid";
    list.forEach((u, i) => grid.appendChild(buildPersonCard(u, i)));
    pane.appendChild(grid);
    return;
  }

  if (state.view === "chats") {
    const unadded = state.suggestedUsers.filter((u) => !state.followingIds.has(u.ownerId)).slice(0, 4);
    if (unadded.length) {
      const stripHeader = document.createElement("div");
      stripHeader.className = "between reveal";
      const t = document.createElement("strong");
      t.textContent = "اقتراحات إضافة الأصدقاء";
      const more = document.createElement("button");
      more.className = "btn-outline";
      more.style.minHeight = "36px";
      more.textContent = "عرض الكل";
      more.onclick = () => {
        state.view = "people";
        document.querySelectorAll(".nav-btn").forEach((b) => b.classList.toggle("active", b.dataset.view === "people"));
        renderMain();
      };
      stripHeader.append(t, more);
      const grid = document.createElement("div");
      grid.className = "people-grid";
      unadded.forEach((u, i) => grid.appendChild(buildPersonCard(u, i)));
      pane.append(stripHeader, grid);
    }

    const conv = state.conversations.find((c) => c.id === state.activeConvId);
    const header = document.createElement("div");
    header.className = "card between reveal";
    const titleEl = document.createElement("h2");
    titleEl.textContent = conv ? conv.title : "المحادثات";
    const status = document.createElement("span");
    status.className = "row muted";
    const dot = document.createElement("span");
    dot.className = "status-dot";
    const txt = document.createElement("span");
    txt.textContent = "متصل مباشرة";
    status.append(dot, txt);
    header.append(titleEl, status);

    const list = document.createElement("div");
    list.className = "card reveal";
    list.style.cssText = "flex:1;display:flex;flex-direction:column;gap:10px;min-height:260px;";
    if (!conv || !state.messages.length) {
      const empty = document.createElement("p");
      empty.className = "muted";
      empty.textContent = conv
        ? "لا توجد رسائل بعد. اكتب رسالة أو اضغط 🎙️ لتسجيل رسالة صوتية!"
        : "اختر محادثة أو أضف صديقاً جديداً لبدء المراسلة.";
      list.appendChild(empty);
    } else {
      state.messages.forEach((m) => {
        const b = document.createElement("div");
        b.className = `msg-bubble ${m.senderId === state.uid ? "mine" : ""}`;
        if (m.type === "VOICE") {
          b.appendChild(buildVoiceBubble(m));
        } else {
          b.textContent = m.text;
        }
        list.appendChild(b);
      });
    }

    // Active Voice Recorder OR Standard Text + Mic Composer
    let composerEl;
    if (state.isRecording) {
      composerEl = document.createElement("div");
      composerEl.className = "voice-composer";

      const cancelBtn = document.createElement("button");
      cancelBtn.className = "btn-outline btn-danger";
      cancelBtn.style.minHeight = "44px";
      cancelBtn.innerHTML = `<span class="material-symbols-rounded">delete</span>`;
      cancelBtn.title = "إلغاء التسجيل";
      cancelBtn.setAttribute("aria-label", "إلغاء التسجيل");
      cancelBtn.onclick = cancelVoiceRecording;

      const recDot = document.createElement("span");
      recDot.className = "voice-rec-dot" + (state.isPaused ? " paused" : "");

      const wave = document.createElement("canvas");
      wave.id = "liveWaveCanvas";
      wave.className = "voice-live-wave";
      wave.width = 240;
      wave.height = 36;

      const timer = document.createElement("span");
      timer.id = "recTimerLabel";
      timer.className = "mono";
      timer.style.fontSize = "12px";
      timer.textContent = fmtDur(state.recSeconds);

      const pauseBtn = document.createElement("button");
      pauseBtn.className = "btn-outline";
      pauseBtn.style.minHeight = "44px";
      pauseBtn.innerHTML = `<span class="material-symbols-rounded">${state.isPaused ? "play_arrow" : "pause"}</span>`;
      pauseBtn.title = state.isPaused ? "استئناف" : "إيقاف مؤقت";
      pauseBtn.setAttribute("aria-label", pauseBtn.title);
      pauseBtn.onclick = togglePauseRecording;

      const sendVoice = document.createElement("button");
      sendVoice.className = "btn";
      sendVoice.style.minHeight = "44px";
      sendVoice.textContent = "إرسال";
      sendVoice.onclick = sendVoiceRecording;

      composerEl.append(cancelBtn, recDot, wave, timer, pauseBtn, sendVoice);
    } else {
      composerEl = document.createElement("div");
      composerEl.className = "row";
      const inp = document.createElement("input");
      inp.className = "input";
      inp.style.flex = "1";
      inp.placeholder = "اكتب رسالة أو سجّل صوتك...";

      const micBtn = document.createElement("button");
      micBtn.className = "mic-btn";
      micBtn.innerHTML = `<span class="material-symbols-rounded">mic</span>`;
      micBtn.title = "تسجيل رسالة صوتية";
      micBtn.setAttribute("aria-label", "تسجيل رسالة صوتية");
      micBtn.onclick = () => {
        if (!conv) { showToast("اختر أو أنشئ محادثة أولاً"); return; }
        startVoiceRecording();
      };

      const send = document.createElement("button");
      send.className = "btn";
      send.textContent = "إرسال";
      send.onclick = async () => {
        const val = inp.value.trim();
        if (!val || !conv || !db || !state.uid) return;
        inp.value = "";
        await addDoc(collection(db, "conversations", conv.id, "messages"), {
          conversationId: conv.id,
          senderId: state.uid,
          memberUids: conv.memberUids || [state.uid],
          type: val.includes("https://veranegm.app/") ? "LINK_CARD" : "TEXT",
          text: val.slice(0, 2000),
          pinned: false,
          edited: false,
          deleted: false,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
        await updateDoc(doc(db, "conversations", conv.id), {
          lastMessage: val.slice(0, 120),
          lastSenderId: state.uid,
          updatedAt: serverTimestamp(),
        });
        playMessageSound("sent");
      };
      inp.addEventListener("keydown", (e) => { if (e.key === "Enter") send.click(); });
      composerEl.append(inp, micBtn, send);
    }

    pane.append(header, list, composerEl);
    return;
  }

  if (state.view === "feed") {
    const box = document.createElement("div");
    box.className = "card reveal";
    const h = document.createElement("h2");
    h.textContent = "VERA FEED";
    const ta = document.createElement("input");
    ta.className = "input";
    ta.style.marginTop = "12px";
    ta.placeholder = "شارك منشوراً حقيقياً مع مجتمع VERA NEGM...";
    const pub = document.createElement("button");
    pub.className = "btn";
    pub.style.marginTop = "10px";
    pub.textContent = "نشر";
    pub.onclick = async () => {
      const caption = ta.value.trim();
      if (!caption || !db || !state.uid || !state.profile) return;
      ta.value = "";
      await addDoc(collection(db, "posts"), {
        authorId: state.uid,
        authorName: state.profile.displayName,
        authorUsername: state.profile.username,
        authorVerified: Boolean(state.profile.verified),
        caption: caption.slice(0, 2000),
        mediaType: "TEXT",
        visibility: "PUBLIC",
        hashtags: [],
        likesCount: 0,
        commentsCount: 0,
        viewsCount: 0,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      showToast("تم نشر المنشور بنجاح");
    };
    box.append(h, ta, pub);
    pane.appendChild(box);

    state.posts.forEach((post, i) => {
      const c = document.createElement("div");
      c.className = "card card-interactive reveal";
      c.style.setProperty("--delay", `${Math.min(i * 45, 280)}ms`);
      const author = document.createElement("div");
      author.className = "row";
      const aName = document.createElement("strong");
      aName.textContent = post.authorName || "Member";
      author.appendChild(aName);
      if (post.authorVerified) {
        const v = document.createElement("span");
        v.className = "badge-verified";
        v.textContent = "✓";
        author.appendChild(v);
      }
      const aHandle = document.createElement("span");
      aHandle.className = "muted mono";
      aHandle.textContent = `@${post.authorUsername || "user"}`;
      author.appendChild(aHandle);
      const body = document.createElement("p");
      body.style.marginTop = "10px";
      body.textContent = post.caption;
      const likeBtn = document.createElement("button");
      likeBtn.className = "btn-outline";
      likeBtn.style.marginTop = "12px";
      likeBtn.textContent = `♥ ${post.likesCount || 0}`;
      likeBtn.onclick = async () => {
        await updateDoc(doc(db, "posts", post.id), {
          likesCount: increment(1),
          updatedAt: serverTimestamp(),
        });
      };
      c.append(author, body, likeBtn);
      pane.appendChild(c);
    });
    return;
  }

  if (state.view === "profile") {
    const p = state.profile || {};
    const card = document.createElement("div");
    card.className = "card reveal";
    card.style.cssText = "display:flex;flex-direction:column;gap:12px;align-items:flex-start;";
    const h = document.createElement("h2");
    h.textContent = p.displayName || "VERA Account";
    const meta = document.createElement("div");
    meta.className = "row";
    const u = document.createElement("span");
    u.className = "mono";
    u.style.color = "var(--vn-accent)";
    u.textContent = `@${p.username || ""} • ${p.userCode || ""}`;
    meta.appendChild(u);
    if (state.isAdmin) {
      const adm = document.createElement("span");
      adm.className = "badge-admin";
      adm.textContent = "👑 المالك / الإدارة";
      meta.appendChild(adm);
    }
    const copyBtn = document.createElement("button");
    copyBtn.className = "btn-outline";
    copyBtn.textContent = "نسخ رمز الحساب";
    copyBtn.onclick = () => {
      navigator.clipboard?.writeText(p.userCode || "");
      showToast("تم نسخ رمز الحساب " + (p.userCode || ""));
    };
    const outBtn = document.createElement("button");
    outBtn.className = "btn-outline btn-danger";
    outBtn.textContent = "تسجيل الخروج";
    outBtn.onclick = () => signOut(auth);
    card.append(h, meta, copyBtn, outBtn);
    pane.appendChild(card);
    return;
  }

  if (state.view === "devices") {
    const card = document.createElement("div");
    card.className = "card reveal";
    const h = document.createElement("h2");
    h.textContent = "الأجهزة المرتبطة (QR Sessions)";
    const p = document.createElement("p");
    p.className = "muted mono";
    p.textContent = `Current Session: ${currentSessionId}`;
    card.append(h, p);
    pane.appendChild(card);
    return;
  }

  const card = document.createElement("div");
  card.className = "card reveal";
  card.style.cssText = "display:flex;flex-direction:column;gap:12px;";
  const h = document.createElement("h2");
  h.textContent = "استوديو المظهر والأصوات";
  const b1 = document.createElement("button");
  b1.className = "btn-outline";
  b1.textContent = "تبديل Electric Cyan / Crimson VN";
  b1.onclick = () => {
    document.body.classList.toggle("theme-crimson");
    showToast("تم تحديث لون الهوية البصرية");
  };
  const b2 = document.createElement("button");
  b2.className = "btn-outline";
  b2.textContent = "تبديل الوضع الداكن / الفاتح";
  b2.onclick = () => {
    document.body.classList.toggle("theme-light");
    showToast("تم تبديل وضع الإضاءة");
  };
  const bSfx = document.createElement("button");
  bSfx.className = messageSoundsEnabled ? "btn" : "btn-outline";
  bSfx.textContent = messageSoundsEnabled
    ? "أصوات إرسال واستلام الرسائل: مفعّلة ✓"
    : "أصوات إرسال واستلام الرسائل: متوقفة";
  bSfx.onclick = () => {
    messageSoundsEnabled = !messageSoundsEnabled;
    localStorage.setItem("vn_msg_sounds", String(messageSoundsEnabled));
    if (messageSoundsEnabled) playMessageSound("sent", true);
    showToast(messageSoundsEnabled ? "تم تفعيل أصوات الرسائل" : "تم كتم أصوات الرسائل");
    renderMain();
  };
  const previewRow = document.createElement("div");
  previewRow.className = "row";
  const bSent = document.createElement("button");
  bSent.className = "btn-outline";
  bSent.style.flex = "1";
  bSent.textContent = "معاينة صوت الإرسال";
  bSent.onclick = () => playMessageSound("sent", true);
  const bRecv = document.createElement("button");
  bRecv.className = "btn-outline";
  bRecv.style.flex = "1";
  bRecv.textContent = "معاينة صوت الاستلام";
  bRecv.onclick = () => playMessageSound("received", true);
  previewRow.append(bSent, bRecv);
  const b3 = document.createElement("button");
  b3.className = "btn-outline";
  b3.textContent = "تجربة نغمة iOS Tri-Tone";
  b3.onclick = () => playChime("ios_tri");
  const b4 = document.createElement("button");
  b4.className = "btn-outline";
  b4.textContent = "تجربة نغمة Android Horizon";
  b4.onclick = () => playChime("android_horizon");
  const bNotif = document.createElement("button");
  const notifGranted = "Notification" in window && Notification.permission === "granted";
  bNotif.className = notifGranted ? "btn-outline" : "btn";
  bNotif.textContent = notifGranted
    ? "إرسال إشعار متصفح اختباري"
    : "تفعيل إشعارات المتصفح الحقيقية";
  bNotif.onclick = async () => {
    if (!("Notification" in window)) {
      showToast("المتصفح لا يدعم إشعارات النظام");
      return;
    }
    const perm = Notification.permission === "granted" ? "granted" : await Notification.requestPermission();
    if (perm === "granted") {
      showBrowserNotification("VERA NEGM • إشعار نشط", "إشعارات الويب تعمل بنجاح 100%!");
      showToast("تم تفعيل الإشعارات");
      renderMain();
    } else {
      showToast("تم رفض صلاحية الإشعارات من المتصفح");
    }
  };
  card.append(h, bNotif, b1, b2, bSfx, previewRow, b3, b4);
  pane.appendChild(card);
}
