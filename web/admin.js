import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  query,
  where,
  onSnapshot,
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  serverTimestamp,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import {
  FIREBASE_CONFIG,
  FIRESTORE_DATABASE_ID,
  ADMIN_EMAIL,
  CATEGORIES,
  formatEtb,
  formatShortDate,
  safeText,
  safeImageUrl,
  photoPlaceholder,
  normalizePhone,
  downloadCsv,
} from "./firebase-config.js";

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DATABASE_ID);

let adminUser = null;
let activeTab = "overview";
let users = [];
let listings = [];
let reports = [];
let reviews = [];
let conversations = [];
let adminDocs = [];
let unsubs = [];
let confirmFn = null;

const $ = (id) => document.getElementById(id);

const TAB_META = {
  overview: ["Overview", "Real-time operational metrics synced across Android and web"],
  users: ["Registered Users", "Inspect accounts, verify sellers, export CSV, and manage user profiles"],
  listings: ["All Listings", "Create, edit, feature, verify, pause, remove, or export marketplace listings"],
  reports: ["Moderation Reports", "Triage flagged listings, pause violations, and resolve reports"],
  reviews: ["Reviews", "Inspect buyer reviews across listings and remove abusive content"],
  conversations: ["Conversations", "Oversight list of active buyer–seller message threads"],
  admins: ["Admins Registry", "Trusted read-only admin accounts configured in Firestore Console"],
};

function toast(msg) {
  const el = $("toast");
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(toast._timer);
  toast._timer = setTimeout(() => el.classList.add("hidden"), 2800);
}

function showErrorBanner(msg) {
  const el = $("admin-sync-error");
  if (!msg) { el.classList.add("hidden"); return; }
  el.textContent = msg;
  el.classList.remove("hidden");
}

function confirmAction(title, msg, okText, fn) {
  $("ac-title").textContent = title;
  $("ac-msg").textContent = msg;
  $("btn-ac-ok").textContent = okText || "Confirm";
  confirmFn = fn;
  $("admin-confirm-modal").classList.remove("hidden");
}

$("btn-ac-cancel").onclick = () => {
  confirmFn = null;
  $("admin-confirm-modal").classList.add("hidden");
};
$("btn-ac-ok").onclick = async () => {
  const fn = confirmFn;
  confirmFn = null;
  $("admin-confirm-modal").classList.add("hidden");
  if (!fn) return;
  try { await fn(); } catch (err) { toast("Error: " + (err?.message || "Action failed")); }
};

function clearUnsubs() {
  unsubs.forEach((fn) => { try { fn(); } catch (_) {} });
  unsubs = [];
}

async function checkIsAdmin(user) {
  if (user.email === ADMIN_EMAIL && user.emailVerified) return true;
  try {
    const snap = await getDoc(doc(db, "admins", user.uid));
    return snap.exists();
  } catch {
    return false;
  }
}

function verificationPill(status, verified) {
  const st = status || (verified ? "verified" : "pending");
  if (st === "verified" || verified) return `<span class="pill pill-green">Verified</span>`;
  if (st === "rejected") return `<span class="pill pill-danger">Rejected</span>`;
  return `<span class="pill pill-amber">Pending</span>`;
}

function switchTab(tab) {
  activeTab = tab;
  document.querySelectorAll("[data-admin-tab]").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.adminTab === tab);
  });
  Object.keys(TAB_META).forEach((key) => {
    const panel = $(`panel-${key}`);
    if (panel) panel.classList.toggle("hidden", key !== tab);
  });
  $("admin-kpi-grid").classList.toggle("hidden", tab !== "overview");
  const [title, sub] = TAB_META[tab] || TAB_META.overview;
  $("admin-page-heading").textContent = title;
  $("admin-page-sub").textContent = sub;
}

document.querySelectorAll("[data-admin-tab]").forEach((btn) => {
  btn.onclick = () => switchTab(btn.dataset.adminTab);
});
$("btn-go-users").onclick = () => switchTab("users");
$("btn-go-reports").onclick = () => switchTab("reports");

function updateCountsAndOverview() {
  const verifiedUsers = users.filter((u) => u.verified || u.verificationStatus === "verified").length;
  const activeListings = listings.filter((l) => l.status === "active").length;
  const featuredListings = listings.filter((l) => l.promoted).length;
  const pendingReports = reports.filter((r) => r.status === "pending");
  const pendingUsers = users.filter((u) => !u.verified && (u.verificationStatus || "pending") === "pending");

  $("kpi-users").textContent = users.length;
  $("kpi-verified").textContent = verifiedUsers;
  $("kpi-active").textContent = activeListings;
  $("kpi-featured").textContent = featuredListings;
  $("kpi-reports").textContent = pendingReports.length;

  $("nav-count-users").textContent = users.length;
  $("nav-count-listings").textContent = listings.length;
  $("nav-count-reports").textContent = pendingReports.length;
  $("nav-count-reviews").textContent = reviews.length;
  $("nav-count-convs").textContent = conversations.length;

  // Category distribution bars
  const realCats = CATEGORIES.filter((c) => c.key !== "all");
  const maxCount = Math.max(1, ...realCats.map((c) => listings.filter((l) => l.categoryKey === c.key).length));
  $("overview-category-bars").innerHTML = realCats.map((cat) => {
    const count = listings.filter((l) => l.categoryKey === cat.key).length;
    const pct = Math.round((count / maxCount) * 100);
    return `
      <div class="bar-row">
        <span style="font-weight:600;">${safeText(cat.labelEn)}</span>
        <div class="bar-track"><div class="bar-fill" style="width:${pct}%; background:${cat.color};"></div></div>
        <strong style="text-align:right;">${count}</strong>
      </div>
    `;
  }).join("");

  // Pending verification queue
  $("overview-pending-users").innerHTML = pendingUsers.slice(0, 5).map((u) => `
    <div style="display:flex; align-items:center; justify-content:space-between; gap:10px; padding:10px; background:var(--subtle); border-radius:14px;">
      <div style="min-width:0;">
        <div style="font-weight:700; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${safeText(u.displayName || "User")}</div>
        <div class="meta">${safeText(u.storeName || "")} ${u.phoneEt ? `· ${safeText(u.phoneEt)}` : ""}</div>
      </div>
      <div style="display:flex; gap:6px; flex-shrink:0;">
        <button class="btn btn-green btn-sm" data-quick-verify="${safeText(u.id)}" data-val="verified" type="button">Verify</button>
        <button class="btn btn-outline btn-sm" data-quick-verify="${safeText(u.id)}" data-val="rejected" type="button">Reject</button>
      </div>
    </div>
  `).join("") || `<p class="meta">All registered sellers have been reviewed.</p>`;

  document.querySelectorAll("[data-quick-verify]").forEach((b) => {
    b.onclick = () => setUserVerification(b.dataset.quickVerify, b.dataset.val, true);
  });

  // Pending reports quick triage
  $("overview-pending-reports").innerHTML = pendingReports.slice(0, 5).map((r) => `
    <div style="display:flex; align-items:center; justify-content:space-between; gap:10px; padding:10px 12px; background:var(--danger-soft); border-radius:14px; flex-wrap:wrap;">
      <div style="min-width:200px; flex:1;">
        <div style="font-weight:700;">${safeText(r.listingTitle || "Listing")}</div>
        <div class="meta">${safeText(r.reason || "")} — reported by ${safeText(r.reporterName || "User")}</div>
      </div>
      <div style="display:flex; gap:6px;">
        <button class="btn btn-green btn-sm" data-ov-rep="${safeText(r.id)}" data-st="resolved" type="button">Resolve</button>
        <button class="btn btn-outline btn-sm" data-ov-pause="${safeText(r.listingId)}" data-repid="${safeText(r.id)}" type="button">Pause Listing</button>
      </div>
    </div>
  `).join("") || `<p class="meta">No pending moderation reports.</p>`;

  document.querySelectorAll("[data-ov-rep]").forEach((b) => {
    b.onclick = async () => {
      await updateDoc(doc(db, "reports", b.dataset.ovRep), { status: b.dataset.st, updatedAt: serverTimestamp() });
      toast("Report resolved");
    };
  });
  document.querySelectorAll("[data-ov-pause]").forEach((b) => {
    b.onclick = async () => {
      await updateDoc(doc(db, "listings", b.dataset.ovPause), { status: "paused", updatedAt: serverTimestamp() });
      await updateDoc(doc(db, "reports", b.dataset.repid), { status: "resolved", updatedAt: serverTimestamp() });
      toast("Listing paused and report resolved");
    };
  });
}

async function setUserVerification(uid, nextStatus, syncListings) {
  const isVer = nextStatus === "verified";
  try {
    await updateDoc(doc(db, "users", uid), {
      verified: isVer,
      verificationStatus: nextStatus,
      updatedAt: serverTimestamp(),
    });
    if (syncListings) {
      const owned = listings.filter((l) => l.ownerId === uid);
      await Promise.all(owned.map((l) =>
        updateDoc(doc(db, "listings", l.id), { ownerVerified: isVer, updatedAt: serverTimestamp() }).catch(() => {})
      ));
    }
    toast(`User marked ${nextStatus}${syncListings ? " (listings synced)" : ""}`);
  } catch (err) {
    toast("Update failed: " + (err?.message || "Permission denied"));
  }
}

function getFilteredUsers() {
  const q = $("users-search").value.trim().toLowerCase();
  const st = $("users-status-filter").value;
  const tp = $("users-type-filter").value;
  return users.filter((u) => {
    const uStatus = u.verificationStatus || (u.verified ? "verified" : "pending");
    if (st !== "all" && uStatus !== st) return false;
    if (tp === "business" && u.businessAccount === false) return false;
    if (tp === "personal" && u.businessAccount !== false) return false;
    if (q) {
      const hay = `${u.displayName || ""} ${u.storeName || ""} ${u.phoneEt || ""} ${u.email || ""} ${u.signupMethod || ""} ${u.id || ""}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  }).sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
}

function renderUsers() {
  const rows = getFilteredUsers();
  $("admin-users-tbody").innerHTML = rows.map((u) => {
    const avatar = safeImageUrl(u.avatarUri);
    const ownedCount = listings.filter((l) => l.ownerId === u.id).length;
    const isVer = u.verified || u.verificationStatus === "verified";
    return `
      <tr>
        <td>
          <div class="thumb-cell">
            <div class="avatar-circle" style="width:40px; height:40px; font-size:0.95rem;">
              ${avatar ? `<img src="${safeText(avatar)}" alt="" />` : safeText((u.displayName || "U").slice(0, 1).toUpperCase())}
            </div>
            <div>
              <strong>${safeText(u.displayName || "Mella User")}</strong>
              <div class="meta">${safeText(u.storeName || "")}</div>
            </div>
          </div>
        </td>
        <td>${safeText(u.phoneEt || "—")}</td>
        <td>${safeText(u.email || "—")}</td>
        <td><span class="pill pill-subtle">${safeText(u.signupMethod === "both" ? "Phone + Email" : (u.signupMethod || "google"))}</span></td>
        <td><span class="pill ${u.businessAccount !== false ? "pill-violet" : "pill-subtle"}">${u.businessAccount !== false ? "Business" : "Personal"}</span></td>
        <td>${verificationPill(u.verificationStatus, u.verified)}</td>
        <td><strong>${ownedCount}</strong></td>
        <td class="meta">${safeText(formatShortDate(u.createdAt))}</td>
        <td><button class="uid-chip" data-copy-uid="${safeText(u.id)}" title="Click to copy UID" type="button">${safeText(u.id.slice(0, 10))}…</button></td>
        <td>
          <div class="row-actions">
            <button class="btn btn-outline btn-sm" data-u-edit="${safeText(u.id)}" type="button">Edit</button>
            <button class="btn ${isVer ? "btn-outline" : "btn-green"} btn-sm" data-u-ver="${safeText(u.id)}" data-next="${isVer ? "pending" : "verified"}" type="button">${isVer ? "Unverify" : "Verify"}</button>
            ${u.verificationStatus !== "rejected" ? `<button class="btn btn-outline btn-sm" data-u-ver="${safeText(u.id)}" data-next="rejected" type="button">Reject</button>` : ""}
            <button class="btn btn-danger btn-sm" data-u-del="${safeText(u.id)}" type="button">Delete</button>
          </div>
        </td>
      </tr>
    `;
  }).join("") || `<tr><td colspan="10" class="meta" style="text-align:center; padding:28px;">No registered users match this filter.</td></tr>`;

  document.querySelectorAll("[data-copy-uid]").forEach((b) => {
    b.onclick = async () => {
      try { await navigator.clipboard.writeText(b.dataset.copyUid); toast("UID copied to clipboard"); }
      catch (_) { toast(b.dataset.copyUid); }
    };
  });
  document.querySelectorAll("[data-u-ver]").forEach((b) => {
    b.onclick = () => setUserVerification(b.dataset.uVer, b.dataset.next, true);
  });
  document.querySelectorAll("[data-u-edit]").forEach((b) => {
    b.onclick = () => {
      const u = users.find((x) => x.id === b.dataset.uEdit);
      if (!u) return;
      $("uf-id").value = u.id;
      $("uf-name").value = u.displayName || "";
      $("uf-store").value = u.storeName || "";
      $("uf-phone").value = u.phoneEt || "";
      $("uf-email").value = u.email || "";
      $("uf-status").value = u.verificationStatus || (u.verified ? "verified" : "pending");
      $("uf-business").checked = u.businessAccount !== false;
      $("uf-sync-listings").checked = true;
      $("user-modal").classList.remove("hidden");
    };
  });
  document.querySelectorAll("[data-u-del]").forEach((b) => {
    b.onclick = () => confirmAction(
      "Delete User Profile?",
      "This removes the Firestore profile document for this user. (Their Firebase Auth login can still be disabled in Firebase Console.)",
      "Delete Profile",
      async () => {
        await deleteDoc(doc(db, "users", b.dataset.uDel));
        toast("User profile deleted");
      }
    );
  });
}

function getFilteredListings() {
  const q = $("admin-search").value.trim().toLowerCase();
  const cat = $("admin-cat-filter").value;
  const st = $("admin-status-filter").value;
  return listings.filter((l) => {
    if (cat !== "all" && l.categoryKey !== cat) return false;
    if (st === "featured" && !l.promoted) return false;
    if (st !== "all" && st !== "featured" && l.status !== st) return false;
    if (q) {
      const hay = `${l.titleEn || ""} ${l.ownerName || ""} ${l.subCityEn || ""} ${l.cityEn || ""}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  }).sort((a, b) => (b.updatedAt?.toMillis?.() || 0) - (a.updatedAt?.toMillis?.() || 0));
}

function renderListings() {
  const rows = getFilteredListings();
  $("admin-listings-tbody").innerHTML = rows.map((l) => `
    <tr>
      <td>
        <div class="thumb-cell">
          <img src="${safeText(photoPlaceholder(l.photoKey))}" alt="" loading="lazy" />
          <div>
            <strong>${safeText(l.titleEn)}</strong>
            <div class="meta">${safeText(l.categoryKey)} · ★ ${Number(l.ratingAvg || 5).toFixed(1)} (${l.reviewCount || 0})</div>
          </div>
        </div>
      </td>
      <td>
        ${safeText(l.ownerName)}
        ${l.ownerVerified ? `<span class="pill pill-green" style="margin-left:4px;">Verified</span>` : ""}
      </td>
      <td>${safeText(l.subCityEn || "")}, ${safeText(l.cityEn || "")}</td>
      <td><strong>${safeText(formatEtb(l.priceEtb))}</strong></td>
      <td>
        <span class="pill ${l.status === "active" ? "pill-green" : l.status === "paused" ? "pill-amber" : "pill-danger"}">${safeText(l.status)}</span>
        ${l.promoted ? `<span class="pill pill-magenta">Featured</span>` : ""}
      </td>
      <td>
        <div class="row-actions">
          <button class="btn btn-outline btn-sm" data-edit="${safeText(l.id)}" type="button">Edit</button>
          <button class="btn btn-outline btn-sm" data-toggle-feat="${safeText(l.id)}" type="button">${l.promoted ? "Unfeature" : "Feature"}</button>
          <button class="btn btn-outline btn-sm" data-toggle-ver="${safeText(l.id)}" type="button">${l.ownerVerified ? "Unverify" : "Verify"}</button>
          <button class="btn btn-outline btn-sm" data-toggle-status="${safeText(l.id)}" type="button">${l.status === "active" ? "Pause" : "Activate"}</button>
          <button class="btn btn-danger btn-sm" data-del="${safeText(l.id)}" type="button">Delete</button>
        </div>
      </td>
    </tr>
  `).join("") || `<tr><td colspan="6" class="meta" style="text-align:center; padding:28px;">No listings found.</td></tr>`;

  document.querySelectorAll("[data-edit]").forEach((b) => {
    b.onclick = () => {
      const item = listings.find((x) => x.id === b.dataset.edit);
      if (!item) return;
      const presets = ["coffee", "apartment", "vehicle", "habesha"];
      $("admin-modal-title").textContent = "Edit Listing";
      $("af-id").value = item.id;
      $("af-title").value = item.titleEn || "";
      $("af-desc").value = item.descriptionEn || "";
      $("af-price").value = item.priceEtb || 0;
      $("af-category").value = item.categoryKey || "products";
      $("af-owner").value = item.ownerName || "";
      $("af-phone").value = item.phoneEt || "";
      $("af-subcity").value = item.subCityEn || "Bole";
      $("af-photo").value = presets.includes(item.photoKey) ? item.photoKey : "coffee";
      $("af-photo-url").value = !presets.includes(item.photoKey) && (item.photoKey || "").startsWith("http") ? item.photoKey : "";
      $("af-status").value = item.status || "active";
      $("af-promoted").checked = Boolean(item.promoted);
      $("af-verified").checked = Boolean(item.ownerVerified);
      $("admin-modal").classList.remove("hidden");
    };
  });

  document.querySelectorAll("[data-toggle-feat]").forEach((b) => {
    b.onclick = async () => {
      const item = listings.find((x) => x.id === b.dataset.toggleFeat);
      if (!item) return;
      try {
        await updateDoc(doc(db, "listings", item.id), { promoted: !item.promoted, updatedAt: serverTimestamp() });
        toast(item.promoted ? "Removed from Featured" : "Marked as Featured");
      } catch (err) { toast("Error: " + err.message); }
    };
  });

  document.querySelectorAll("[data-toggle-ver]").forEach((b) => {
    b.onclick = async () => {
      const item = listings.find((x) => x.id === b.dataset.toggleVer);
      if (!item) return;
      try {
        await updateDoc(doc(db, "listings", item.id), { ownerVerified: !item.ownerVerified, updatedAt: serverTimestamp() });
        toast(item.ownerVerified ? "Verification removed" : "Seller verified on listing");
      } catch (err) { toast("Error: " + err.message); }
    };
  });

  document.querySelectorAll("[data-toggle-status]").forEach((b) => {
    b.onclick = async () => {
      const item = listings.find((x) => x.id === b.dataset.toggleStatus);
      if (!item) return;
      const next = item.status === "active" ? "paused" : "active";
      try {
        await updateDoc(doc(db, "listings", item.id), { status: next, updatedAt: serverTimestamp() });
        toast(`Listing set to ${next}`);
      } catch (err) { toast("Error: " + err.message); }
    };
  });

  document.querySelectorAll("[data-del]").forEach((b) => {
    b.onclick = () => confirmAction(
      "Delete Listing?",
      "Delete this listing across all Android and web devices permanently?",
      "Delete",
      async () => {
        await deleteDoc(doc(db, "listings", b.dataset.del));
        toast("Listing deleted");
      }
    );
  });
}

function renderReports() {
  const st = $("reports-status-filter").value;
  const rows = reports.filter((r) => st === "all" || r.status === st)
    .sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));

  $("admin-reports-tbody").innerHTML = rows.map((r) => {
    const linked = listings.find((l) => l.id === r.listingId);
    return `
      <tr>
        <td>
          <strong>${safeText(r.listingTitle)}</strong>
          <div class="meta">${linked ? `Live status: ${safeText(linked.status)}` : "Listing deleted"}</div>
        </td>
        <td style="max-width:260px;">${safeText(r.reason)}</td>
        <td>${safeText(r.reporterName)}</td>
        <td class="meta">${safeText(formatShortDate(r.createdAt))}</td>
        <td><span class="pill ${r.status === "pending" ? "pill-danger" : r.status === "resolved" ? "pill-green" : "pill-subtle"}">${safeText(r.status)}</span></td>
        <td>
          <div class="row-actions">
            ${r.status === "pending" ? `
              <button class="btn btn-green btn-sm" data-rep="${safeText(r.id)}" data-st="resolved" type="button">Resolve</button>
              <button class="btn btn-outline btn-sm" data-rep="${safeText(r.id)}" data-st="dismissed" type="button">Dismiss</button>
            ` : ""}
            ${linked && linked.status === "active" ? `<button class="btn btn-outline btn-sm" data-rep-pause="${safeText(linked.id)}" data-repid="${safeText(r.id)}" type="button">Pause Listing</button>` : ""}
            <button class="btn btn-danger btn-sm" data-rep-del="${safeText(r.id)}" type="button">Delete</button>
          </div>
        </td>
      </tr>
    `;
  }).join("") || `<tr><td colspan="6" class="meta" style="text-align:center; padding:28px;">No moderation reports match this filter.</td></tr>`;

  document.querySelectorAll("[data-rep]").forEach((b) => {
    b.onclick = async () => {
      try {
        await updateDoc(doc(db, "reports", b.dataset.rep), { status: b.dataset.st, updatedAt: serverTimestamp() });
        toast(`Report marked ${b.dataset.st}`);
      } catch (err) { toast("Error: " + err.message); }
    };
  });
  document.querySelectorAll("[data-rep-pause]").forEach((b) => {
    b.onclick = async () => {
      try {
        await updateDoc(doc(db, "listings", b.dataset.repPause), { status: "paused", updatedAt: serverTimestamp() });
        await updateDoc(doc(db, "reports", b.dataset.repid), { status: "resolved", updatedAt: serverTimestamp() });
        toast("Listing paused and report resolved");
      } catch (err) { toast("Error: " + err.message); }
    };
  });
  document.querySelectorAll("[data-rep-del]").forEach((b) => {
    b.onclick = () => confirmAction("Delete Report?", "Permanently remove this moderation report record?", "Delete", async () => {
      await deleteDoc(doc(db, "reports", b.dataset.repDel));
      toast("Report deleted");
    });
  });
}

function renderReviews() {
  const q = $("reviews-search").value.trim().toLowerCase();
  const rows = reviews.filter((r) => {
    if (!q) return true;
    const lst = listings.find((l) => l.id === r.listingId);
    const hay = `${r.comment || ""} ${r.authorName || ""} ${(lst && lst.titleEn) || ""}`.toLowerCase();
    return hay.includes(q);
  }).sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));

  $("admin-reviews-tbody").innerHTML = rows.map((r) => {
    const lst = listings.find((l) => l.id === r.listingId);
    return `
      <tr>
        <td><strong>${safeText((lst && lst.titleEn) || r.listingId)}</strong></td>
        <td>${safeText(r.authorName || "Buyer")}</td>
        <td><span class="pill pill-amber">★ ${Number(r.rating || 5)}</span></td>
        <td style="max-width:300px;">${safeText(r.comment || "")}</td>
        <td class="meta">${safeText(formatShortDate(r.createdAt))}</td>
        <td>
          <button class="btn btn-danger btn-sm" data-rev-del="${safeText(r.id)}" type="button">Delete</button>
        </td>
      </tr>
    `;
  }).join("") || `<tr><td colspan="6" class="meta" style="text-align:center; padding:28px;">No reviews found.</td></tr>`;

  document.querySelectorAll("[data-rev-del]").forEach((b) => {
    b.onclick = () => confirmAction("Delete Review?", "Remove this review permanently?", "Delete", async () => {
      await deleteDoc(doc(db, "reviews", b.dataset.revDel));
      toast("Review deleted");
    });
  });
}

function renderConversations() {
  const rows = [...conversations].sort((a, b) => (b.updatedAt?.toMillis?.() || 0) - (a.updatedAt?.toMillis?.() || 0));
  $("admin-convs-tbody").innerHTML = rows.map((cv) => `
    <tr>
      <td><strong>${safeText(cv.listingTitle || cv.listingId)}</strong></td>
      <td>${safeText(cv.peerName || "Seller")}</td>
      <td>${(cv.participantIds || []).length} users</td>
      <td class="meta">${safeText(formatShortDate(cv.updatedAt))}</td>
      <td>
        <button class="btn btn-danger btn-sm" data-conv-del="${safeText(cv.id)}" type="button">Delete Thread</button>
      </td>
    </tr>
  `).join("") || `<tr><td colspan="5" class="meta" style="text-align:center; padding:28px;">No conversations yet.</td></tr>`;

  document.querySelectorAll("[data-conv-del]").forEach((b) => {
    b.onclick = () => confirmAction("Delete Thread?", "Remove this conversation document permanently?", "Delete", async () => {
      await deleteDoc(doc(db, "conversations", b.dataset.convDel));
      toast("Conversation deleted");
    });
  });
}

function renderAdminsRegistry() {
  $("admin-registry-tbody").innerHTML = adminDocs.map((a) => {
    const matched = users.find((u) => u.id === a.id);
    return `
      <tr>
        <td><code style="font-size:0.8rem;">${safeText(a.id)}</code></td>
        <td>${matched ? `${safeText(matched.displayName)} (${safeText(matched.storeName)})` : `<span class="meta">No user profile doc</span>`}</td>
        <td class="meta">${safeText(a.note || a.role || "Trusted Admin")}</td>
      </tr>
    `;
  }).join("") || `<tr><td colspan="3" class="meta" style="text-align:center; padding:24px;">No extra admin UID documents in /admins yet. Only ${safeText(ADMIN_EMAIL)} is active.</td></tr>`;
}

// ---- Filters & Export ----
$("users-search").oninput = renderUsers;
$("users-status-filter").onchange = renderUsers;
$("users-type-filter").onchange = renderUsers;
$("admin-search").oninput = renderListings;
$("admin-cat-filter").onchange = renderListings;
$("admin-status-filter").onchange = renderListings;
$("reports-status-filter").onchange = renderReports;
$("reviews-search").oninput = renderReviews;

$("btn-export-users").onclick = () => {
  const rows = getFilteredUsers().map((u) => [
    u.id, u.displayName || "", u.storeName || "", u.phoneEt || "", u.email || "",
    u.signupMethod || "google",
    u.businessAccount !== false ? "business" : "personal",
    u.verificationStatus || (u.verified ? "verified" : "pending"),
    listings.filter((l) => l.ownerId === u.id).length,
    formatShortDate(u.createdAt),
  ]);
  downloadCsv("mella-users.csv", ["UID", "Display Name", "Store Name", "Phone", "Email", "Signup Method", "Type", "Verification", "Listings", "Joined"], rows);
  toast("Exported mella-users.csv");
};

$("btn-export-listings").onclick = () => {
  const rows = getFilteredListings().map((l) => [
    l.id, l.titleEn || "", l.categoryKey || "", l.ownerName || "", l.ownerVerified ? "yes" : "no",
    l.subCityEn || "", l.cityEn || "", l.priceEtb || 0, l.status || "", l.promoted ? "yes" : "no",
    l.ratingAvg || 5, l.reviewCount || 0,
  ]);
  downloadCsv("mella-listings.csv", ["ID", "Title", "Category", "Seller", "Verified", "Area", "City", "Price ETB", "Status", "Featured", "Rating", "Reviews"], rows);
  toast("Exported mella-listings.csv");
};

// ---- Add / Edit Listing Modal ----
$("btn-admin-add-listing").onclick = () => {
  $("admin-modal-title").textContent = "Add Listing";
  $("admin-listing-form").reset();
  $("af-id").value = "";
  $("af-owner").value = "Mella Official";
  $("af-subcity").value = "Bole";
  $("af-status").value = "active";
  $("af-photo-url").value = "";
  $("admin-modal").classList.remove("hidden");
};
$("btn-admin-close-modal").onclick = () => $("admin-modal").classList.add("hidden");

$("admin-listing-form").onsubmit = async (e) => {
  e.preventDefault();
  if (!adminUser) return;
  const existingId = $("af-id").value.trim();
  const title = $("af-title").value.trim();
  const desc = $("af-desc").value.trim();
  const customUrl = $("af-photo-url").value.trim();
  const photoKey = customUrl && (customUrl.startsWith("https://") || customUrl.startsWith("http://"))
    ? customUrl.slice(0, 600)
    : $("af-photo").value;

  const payload = {
    ownerName: $("af-owner").value.trim().slice(0, 100),
    ownerVerified: $("af-verified").checked,
    categoryKey: $("af-category").value,
    titleEn: title.slice(0, 120),
    titleAm: title.slice(0, 120),
    descriptionEn: desc.slice(0, 2000),
    descriptionAm: desc.slice(0, 2000),
    priceEtb: Math.max(0, Math.round(Number($("af-price").value || 0))),
    cityEn: "Addis Ababa",
    cityAm: "አዲስ አበባ",
    subCityEn: $("af-subcity").value.trim().slice(0, 80),
    subCityAm: $("af-subcity").value.trim().slice(0, 80),
    photoKey,
    phoneEt: normalizePhone($("af-phone").value.trim()).slice(0, 30),
    promoted: $("af-promoted").checked,
    status: $("af-status").value,
    updatedAt: serverTimestamp(),
  };

  try {
    if (existingId) {
      await updateDoc(doc(db, "listings", existingId), payload);
      toast("Listing updated live");
    } else {
      const newId = "lst_" + crypto.randomUUID().slice(0, 12).replace(/-/g, "");
      await setDoc(doc(db, "listings", newId), {
        ...payload,
        ownerId: adminUser.uid,
        approxLat: 9.0054,
        approxLng: 38.7867,
        locationSource: "manual",
        conditionKey: "new",
        priceUnitEn: "",
        priceUnitAm: "",
        ratingAvg: 5.0,
        reviewCount: 0,
        createdAt: serverTimestamp(),
      });
      toast("Listing added live");
    }
    $("admin-modal").classList.add("hidden");
  } catch (err) {
    toast("Save failed: " + err.message);
  }
};

// ---- Edit User Modal ----
$("btn-user-close-modal").onclick = () => $("user-modal").classList.add("hidden");
$("admin-user-form").onsubmit = async (e) => {
  e.preventDefault();
  const uid = $("uf-id").value.trim();
  if (!uid) return;
  const status = $("uf-status").value;
  const isVer = status === "verified";
  try {
    await updateDoc(doc(db, "users", uid), {
      displayName: $("uf-name").value.trim().slice(0, 80) || "Mella User",
      storeName: $("uf-store").value.trim().slice(0, 80) || "My Store",
      phoneEt: normalizePhone($("uf-phone").value.trim()).slice(0, 30),
      email: $("uf-email").value.trim().slice(0, 160),
      businessAccount: $("uf-business").checked,
      verified: isVer,
      verificationStatus: status,
      updatedAt: serverTimestamp(),
    });
    if ($("uf-sync-listings").checked) {
      const owned = listings.filter((l) => l.ownerId === uid);
      await Promise.all(owned.map((l) =>
        updateDoc(doc(db, "listings", l.id), { ownerVerified: isVer, updatedAt: serverTimestamp() }).catch(() => {})
      ));
    }
    $("user-modal").classList.add("hidden");
    toast("User profile updated live");
  } catch (err) {
    toast("Update failed: " + err.message);
  }
};

// ---- Auth ----
const doSignIn = async () => {
  $("admin-auth-error").textContent = "";
  try {
    await signInWithPopup(auth, new GoogleAuthProvider());
  } catch (err) {
    $("admin-auth-error").textContent = err?.message || "Sign-in failed";
  }
};

$("btn-admin-signin").onclick = doSignIn;
$("btn-admin-signout").onclick = () => signOut(auth);
$("btn-admin-signout-mobile").onclick = () => signOut(auth);
$("btn-denied-signout").onclick = () => signOut(auth);

onAuthStateChanged(auth, async (user) => {
  adminUser = user;
  clearUnsubs();
  showErrorBanner("");

  if (!user) {
    $("admin-auth-view").classList.remove("hidden");
    $("admin-denied-view").classList.add("hidden");
    $("admin-app-view").classList.add("hidden");
    return;
  }

  const allowed = await checkIsAdmin(user);
  if (!allowed) {
    $("admin-auth-view").classList.add("hidden");
    $("admin-app-view").classList.add("hidden");
    $("admin-denied-view").classList.remove("hidden");
    $("denied-email-msg").textContent = `${user.email || user.uid} is not authorized as a Mella admin.`;
    return;
  }

  $("admin-auth-view").classList.add("hidden");
  $("admin-denied-view").classList.add("hidden");
  $("admin-app-view").classList.remove("hidden");
  $("admin-user-label").textContent = user.email || user.uid;

  unsubs.push(onSnapshot(collection(db, "users"), (snap) => {
    users = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    updateCountsAndOverview();
    renderUsers();
    renderAdminsRegistry();
  }, (err) => showErrorBanner("Users listener error: " + err.message)));

  unsubs.push(onSnapshot(collection(db, "listings"), (snap) => {
    listings = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    updateCountsAndOverview();
    renderUsers();
    renderListings();
    renderReports();
    renderReviews();
  }, (err) => showErrorBanner("Listings listener error: " + err.message)));

  unsubs.push(onSnapshot(collection(db, "reports"), (snap) => {
    reports = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    updateCountsAndOverview();
    renderReports();
  }, (err) => showErrorBanner("Reports listener error: " + err.message)));

  unsubs.push(onSnapshot(
    query(collection(db, "reviews"), where("listingId", ">=", "")),
    (snap) => {
      reviews = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      updateCountsAndOverview();
      renderReviews();
    },
    (err) => toast("Reviews notice: " + err.message)
  ));

  unsubs.push(onSnapshot(collection(db, "conversations"), (snap) => {
    conversations = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    updateCountsAndOverview();
    renderConversations();
  }, (err) => toast("Conversations notice: " + err.message)));

  unsubs.push(onSnapshot(collection(db, "admins"), (snap) => {
    adminDocs = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    renderAdminsRegistry();
  }, (err) => toast("Admins list notice: " + err.message)));

  switchTab(activeTab);
});
