import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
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
  toastTimer = setTimeout(() => toastEl.classList.remove("show"), 3200);
}

// --- Web Audio API synthesizer matching the Android app's chimes ---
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
setTimeout(() => splash?.classList.add("hidden"), 2000);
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
  setStatus(true, `متصل بقاعدة البيانات الحية: ${cfg.projectId}`);
} else {
  setStatus(false, "أضف apiKey و appId في web/firebase-config.js لتفعيل تسجيل الدخول الحقيقي والمزامنة السحابية.");
  googleBtn.disabled = true;
}

// --- QR Session Generator (Connected to Firestore when signed in) ---
let currentSessionId = "";
function generateQrSession() {
  currentSessionId = "vn_" + Math.random().toString(36).slice(2, 12);
  const payload = `veranegm://qr-login/${currentSessionId}`;
  qrLabel.textContent = payload;
  if (window.QRCode && qrCanvas) {
    window.QRCode.toCanvas(qrCanvas, payload, {
      width: 210,
      margin: 1,
      color: { dark: "#060a14", light: "#ffffff" },
    });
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

// --- Real Google Sign-In (Zero Guest / Zero Mock) ---
googleBtn.addEventListener("click", async () => {
  if (!auth) return;
  authError.classList.add("hidden");
  googleBtn.disabled = true;
  try {
    const provider = new GoogleAuthProvider();
    await signInWithPopup(auth, provider);
    playChime("ios_tri");
  } catch (err) {
    authError.textContent = err?.message || "تعذر تسجيل الدخول عبر Google.";
    authError.classList.remove("hidden");
  } finally {
    googleBtn.disabled = false;
  }
});

// --- Authenticated Real State ---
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
};

const unsubs = [];
let unsubMessages = null;

function clearSubs() {
  unsubs.forEach((fn) => fn());
  unsubs.length = 0;
  if (unsubMessages) { unsubMessages(); unsubMessages = null; }
}

function makeUserCode() {
  const n = Math.floor(100000 + Math.random() * 900000);
  return `VN-${n}`;
}

function sanitizeHandle(raw) {
  return (raw || "vera_user").toLowerCase().replace(/[^a-z0-9_.]/g, "").slice(0, 28) || "vera_user";
}

async function ensureUserProfile(user) {
  const ref = doc(db, "users", user.uid);
  const snap = await getDoc(ref);
  if (snap.exists()) {
    return { id: snap.id, ...snap.data() };
  }
  const baseHandle = sanitizeHandle((user.email || "user").split("@")[0]);
  const username = `${baseHandle}_${user.uid.slice(0, 4).toLowerCase()}`;
  const userCode = makeUserCode();
  const profile = {
    ownerId: user.uid,
    displayName: (user.displayName || baseHandle).slice(0, 80),
    username,
    userCode,
    bio: "",
    avatarUrl: (user.photoURL || "").slice(0, 500),
    coverUrl: "",
    verified: false,
    qrToken: crypto.randomUUID().replace(/-/g, "").slice(0, 20),
    socialLinks: [],
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  await setDoc(ref, profile);
  await setDoc(doc(db, "users", user.uid, "private", "account"), {
    ownerId: user.uid,
    email: user.email || "",
    phone: user.phoneNumber || "",
    accountStatus: "ACTIVE",
    quietHoursEnabled: false,
    hideMessagePreview: false,
    updatedAt: serverTimestamp(),
  });
  return { id: user.uid, ...profile };
}

function subscribeAll(uid) {
  clearSubs();

  // Real Friend Suggestions (all real profiles from Firestore /users excluding self)
  unsubs.push(
    onSnapshot(query(collection(db, "users"), orderBy("createdAt", "desc"), limit(30)), (snap) => {
      state.suggestedUsers = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .filter((u) => u.ownerId && u.ownerId !== uid);
      if (state.view === "people" || state.view === "chats") renderMain();
    })
  );

  // Following list
  unsubs.push(
    onSnapshot(collection(db, "users", uid, "following"), (snap) => {
      state.followingIds = new Set(snap.docs.map((d) => d.id));
      if (state.view === "people" || state.view === "chats") renderMain();
    })
  );

  // Conversations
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

  // Public VERA FEED posts
  unsubs.push(
    onSnapshot(query(collection(db, "posts"), where("visibility", "==", "PUBLIC")), (snap) => {
      state.posts = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      if (state.view === "feed") renderMain();
    })
  );
}

function selectConversation(convId) {
  state.activeConvId = convId;
  if (unsubMessages) { unsubMessages(); unsubMessages = null; }
  if (!db || !state.uid) return;
  unsubMessages = onSnapshot(
    query(collection(db, "conversations", convId, "messages"), where("memberUids", "array-contains", state.uid)),
    (snap) => {
      state.messages = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (a.createdAt?.seconds || 0) - (b.createdAt?.seconds || 0));
      if (state.view === "chats") renderMain();
    }
  );
}

if (auth) {
  onAuthStateChanged(auth, async (user) => {
    if (!user) {
      clearSubs();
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
      authError.textContent = e?.message || "تعذر تحميل ملف الحساب.";
      authError.classList.remove("hidden");
    }
  });
}

// --- Navigation ---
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

// --- Inline Modal for New Conversation ---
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

// --- Actions ---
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

// --- Rendering ---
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
  msgBtn.textContent = "💬";
  msgBtn.title = "مراسلة";
  msgBtn.onclick = (e) => { e.stopPropagation(); openDirectChatWith(person); };

  actions.append(addBtn, msgBtn);
  card.append(av, nameRow, handle, code, actions);
  return card;
}

function renderMain() {
  const pane = document.getElementById("mainPane");
  pane.innerHTML = "";

  if (state.view === "people") {
    const header = document.createElement("div");
    header.className = "card between reveal";
    header.innerHTML = "";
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
    // Quick Suggested People strip inside Chats too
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
        ? "لا توجد رسائل بعد. ابدأ المحادثة الآن!"
        : "اختر محادثة أو أضف صديقاً جديداً لبدء المراسلة.";
      list.appendChild(empty);
    } else {
      state.messages.forEach((m) => {
        const b = document.createElement("div");
        b.className = `msg-bubble ${m.senderId === state.uid ? "mine" : ""}`;
        b.textContent = m.text;
        list.appendChild(b);
      });
    }

    const composer = document.createElement("div");
    composer.className = "row";
    const inp = document.createElement("input");
    inp.className = "input";
    inp.style.flex = "1";
    inp.placeholder = "اكتب رسالة...";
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
      playChime("ios_tri");
    };
    inp.addEventListener("keydown", (e) => { if (e.key === "Enter") send.click(); });
    composer.append(inp, send);
    pane.append(header, list, composer);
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
    card.innerHTML = "";
    const h = document.createElement("h2");
    h.textContent = "الأجهزة المرتبطة (QR Sessions)";
    const p = document.createElement("p");
    p.className = "muted mono";
    p.textContent = `Current Session: ${currentSessionId}`;
    card.append(h, p);
    pane.appendChild(card);
    return;
  }

  // Settings / Appearance & Sound Studio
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
