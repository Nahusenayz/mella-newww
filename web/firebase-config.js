// Shared Firebase configuration & domain helpers for Mella Web Storefront & Separate Admin Portal.
// Project & named Firestore database match app/google-services.json and
// app/src/main/res/values/firebase_applet_config.xml.
export const FIREBASE_CONFIG = {
  apiKey: "AIzaSyDEhOi5XJkBw2yeKTqxAAkgNqMO6FmqR5U",
  authDomain: "diesel-nova-450412-f6.firebaseapp.com",
  projectId: "diesel-nova-450412-f6",
  storageBucket: "diesel-nova-450412-f6.firebasestorage.app",
  messagingSenderId: "181619328464",
  appId: "1:181619328464:android:1f1b82575d4d410ac7a5d5",
};

export const FIRESTORE_DATABASE_ID =
  "ai-studio-android-mella-4acf96fe-3d99-4879-8127-578fd2e3709e";

export const ADMIN_EMAIL = "itsnz333@gmail.com";

export const PHOTO_PRESETS = [
  { key: "coffee", labelEn: "Coffee", labelAm: "ቡና", src: "img/img_listing_coffee.jpg" },
  { key: "apartment", labelEn: "Property", labelAm: "ንብረት", src: "img/img_listing_apartment.jpg" },
  { key: "vehicle", labelEn: "Vehicle", labelAm: "መኪና", src: "img/img_listing_vehicle.jpg" },
  { key: "habesha", labelEn: "Fashion", labelAm: "ፋሽን", src: "img/img_listing_habesha.jpg" },
];

export const CATEGORIES = [
  { key: "all", labelEn: "All", labelAm: "ሁሉም", color: "#B81D6B" },
  { key: "products", labelEn: "Products", labelAm: "ምርቶች", color: "#B81D6B" },
  { key: "services", labelEn: "Services", labelAm: "አገልግሎቶች", color: "#5B3FD9" },
  { key: "properties", labelEn: "Properties", labelAm: "ንብረቶች", color: "#0E4D64" },
  { key: "vehicles", labelEn: "Vehicles", labelAm: "ተሽከርካሪዎች", color: "#1E1147" },
  { key: "businesses", labelEn: "Businesses", labelAm: "ንግዶች", color: "#0F9D75" },
  { key: "jobs", labelEn: "Jobs", labelAm: "ሥራዎች", color: "#D97706" },
];

export const CONDITIONS = [
  { key: "new", labelEn: "New", labelAm: "አዲስ" },
  { key: "like_new", labelEn: "Like New", labelAm: "እንደ አዲስ" },
  { key: "used", labelEn: "Used", labelAm: "ያገለገለ" },
  { key: "na", labelEn: "N/A", labelAm: "የለም" },
];

export const SORT_ORDERS = [
  { key: "nearest", labelEn: "Nearest", labelAm: "በቅርብ ያሉ" },
  { key: "popular", labelEn: "Popular", labelAm: "ተወዳጅ" },
  { key: "price_low", labelEn: "Price: Low", labelAm: "ዋጋ: ዝቅተኛ" },
  { key: "price_high", labelEn: "Price: High", labelAm: "ዋጋ: ከፍተኛ" },
];

export const ETHIOPIAN_LOCATIONS = [
  { id: "bole", cityEn: "Addis Ababa", cityAm: "አዲስ አበባ", areaEn: "Bole", areaAm: "ቦሌ", lat: 8.9974, lng: 38.7867 },
  { id: "kotebe", cityEn: "Addis Ababa", cityAm: "አዲስ አበባ", areaEn: "Kotebe", areaAm: "ኮተቤ", lat: 9.0376, lng: 38.8266 },
  { id: "kazanchis", cityEn: "Addis Ababa", cityAm: "አዲስ አበባ", areaEn: "Kazanchis", areaAm: "ካዛንቺስ", lat: 9.0156, lng: 38.7689 },
  { id: "piassa", cityEn: "Addis Ababa", cityAm: "አዲስ አበባ", areaEn: "Piassa", areaAm: "ፒያሳ", lat: 9.0358, lng: 38.7525 },
  { id: "sarbet", cityEn: "Addis Ababa", cityAm: "አዲስ አበባ", areaEn: "Sarbet", areaAm: "ሳርቤት", lat: 9.0005, lng: 38.7380 },
  { id: "cmc", cityEn: "Addis Ababa", cityAm: "አዲስ አበባ", areaEn: "CMC", areaAm: "ሲኤምሲ", lat: 9.0218, lng: 38.8421 },
  { id: "hawassa", cityEn: "Hawassa", cityAm: "ሀዋሳ", areaEn: "Lakeshore", areaAm: "ሐይቅ ዳርቻ", lat: 7.0504, lng: 38.4955 },
  { id: "bahir_dar", cityEn: "Bahir Dar", cityAm: "ባህር ዳር", areaEn: "Belay Zeleke", areaAm: "በላይ ዘለቀ", lat: 11.5936, lng: 37.3908 },
  { id: "adama", cityEn: "Adama", cityAm: "አዳማ", areaEn: "Posta Bet", areaAm: "ፖስታ ቤት", lat: 8.5414, lng: 39.2689 },
];

export function haversineKm(lat1, lng1, lat2, lng2) {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLng = ((lng2 - lng1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos((lat1 * Math.PI) / 180) *
      Math.cos((lat2 * Math.PI) / 180) *
      Math.sin(dLng / 2) ** 2;
  return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10) / 10;
}

export function isInsideEthiopia(lat, lng) {
  return lat >= 3.2 && lat <= 14.9 && lng >= 32.9 && lng <= 48.0;
}

export function normalizePhone(raw) {
  const cleaned = String(raw || "").trim().replace(/[\s\-()]+/g, "");
  if (!cleaned) return "";
  if (cleaned.startsWith("+")) return cleaned;
  if (cleaned.startsWith("00")) return "+" + cleaned.slice(2);
  if (cleaned.startsWith("251") && cleaned.length >= 12) return "+" + cleaned;
  if (cleaned.startsWith("0") && cleaned.length === 10) return "+251" + cleaned.slice(1);
  if (cleaned.length === 9 && (cleaned.startsWith("9") || cleaned.startsWith("7"))) return "+251" + cleaned;
  return cleaned;
}

export function isValidOptionalPhone(raw) {
  const norm = normalizePhone(raw);
  if (!norm) return true;
  return /^\+[1-9]\d{7,14}$/.test(norm);
}

export function formatEtb(amount, lang = "en") {
  const formatted = Number(amount || 0).toLocaleString("en-US");
  return lang === "am" ? `${formatted} ብር` : `ETB ${formatted}`;
}

export function formatDistance(km, lang = "en") {
  const val = Number(km || 0).toFixed(1);
  return lang === "am" ? `${val} ኪ.ሜ` : `${val} km`;
}

export function formatShortDate(ts) {
  if (!ts) return "—";
  const d = typeof ts.toDate === "function" ? ts.toDate() : (ts instanceof Date ? ts : null);
  if (!d) return "—";
  return d.toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" });
}

export function formatTime(ts) {
  if (!ts) return "";
  const d = typeof ts.toDate === "function" ? ts.toDate() : (ts instanceof Date ? ts : null);
  if (!d) return "";
  return d.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
}

export function safeText(value) {
  return String(value ?? "").replace(/[&<>"']/g, (ch) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;",
  }[ch]));
}

export function safeImageUrl(value) {
  const str = String(value || "").trim();
  if (str.startsWith("https://") || str.startsWith("http://") || str.startsWith("data:image/")) {
    return str;
  }
  return "";
}

export function photoPlaceholder(key) {
  if (typeof key === "string" && (key.startsWith("https://") || key.startsWith("http://"))) {
    return key;
  }
  const photos = {
    coffee: "img/img_listing_coffee.jpg",
    apartment: "img/img_listing_apartment.jpg",
    vehicle: "img/img_listing_vehicle.jpg",
    habesha: "img/img_listing_habesha.jpg",
  };
  return photos[key] || "img/img_listing_habesha.jpg";
}

export function downloadCsv(filename, headers, rows) {
  const escapeCell = (val) => {
    const s = String(val ?? "");
    if (/[",\n\r]/.test(s)) return `"${s.replace(/"/g, '""')}"`;
    return s;
  };
  const csv = [headers.map(escapeCell).join(","), ...rows.map((r) => r.map(escapeCell).join(","))].join("\r\n");
  const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}
