// Shared Firebase configuration for Mella Web Storefront & Separate Admin Portal.
// Project & named Firestore database match app/google-services.json and
// app/src/main/res/values/firebase_applet_config.xml.
//
// NOTE: When you register a Web App inside Firebase Console (Project Settings -> Your apps -> Web),
// replace `appId` below with the generated Web appId (optional for Auth + Firestore).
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

export const CATEGORIES = [
  { key: "all", labelEn: "All", labelAm: "ሁሉም" },
  { key: "products", labelEn: "Products", labelAm: "ምርቶች" },
  { key: "services", labelEn: "Services", labelAm: "አገልግሎቶች" },
  { key: "properties", labelEn: "Properties", labelAm: "ንብረቶች" },
  { key: "vehicles", labelEn: "Vehicles", labelAm: "ተሽከርካሪዎች" },
  { key: "businesses", labelEn: "Businesses", labelAm: "ንግዶች" },
  { key: "jobs", labelEn: "Jobs", labelAm: "ሥራዎች" },
];

export const ETHIOPIAN_LOCATIONS = [
  { id: "bole", cityEn: "Addis Ababa", areaEn: "Bole", lat: 8.9974, lng: 38.7867 },
  { id: "kotebe", cityEn: "Addis Ababa", areaEn: "Kotebe", lat: 9.0376, lng: 38.8266 },
  { id: "kazanchis", cityEn: "Addis Ababa", areaEn: "Kazanchis", lat: 9.0156, lng: 38.7689 },
  { id: "piassa", cityEn: "Addis Ababa", areaEn: "Piassa", lat: 9.0358, lng: 38.7525 },
  { id: "sarbet", cityEn: "Addis Ababa", areaEn: "Sarbet", lat: 9.0005, lng: 38.7380 },
  { id: "cmc", cityEn: "Addis Ababa", areaEn: "CMC", lat: 9.0218, lng: 38.8421 },
  { id: "hawassa", cityEn: "Hawassa", areaEn: "Lakeshore", lat: 7.0504, lng: 38.4955 },
  { id: "bahir_dar", cityEn: "Bahir Dar", areaEn: "Belay Zeleke", lat: 11.5936, lng: 37.3908 },
  { id: "adama", cityEn: "Adama", areaEn: "Posta Bet", lat: 8.5414, lng: 39.2689 },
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

export function formatEtb(amount) {
  return "ETB " + Number(amount || 0).toLocaleString("en-US");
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

export function photoPlaceholder(key) {
  const colors = {
    coffee: ["#6F4E37", "#D9A066"],
    apartment: ["#0E4D64", "#48CAE4"],
    vehicle: ["#1E1147", "#7209B7"],
    habesha: ["#B81D6B", "#FF758F"],
  };
  if (typeof key === "string" && key.startsWith("http")) return key;
  const [c1, c2] = colors[key] || ["#0E9B4B", "#52B788"];
  const label = (key || "mella").toUpperCase();
  const svg = `<svg xmlns='http://www.w3.org/2000/svg' width='640' height='420'><defs><linearGradient id='g' x1='0' y1='0' x2='1' y2='1'><stop offset='0%' stop-color='${c1}'/><stop offset='100%' stop-color='${c2}'/></linearGradient></defs><rect width='100%' height='100%' fill='url(%23g)'/><text x='50%' y='52%' dominant-baseline='middle' text-anchor='middle' fill='rgba(255,255,255,0.88)' font-family='sans-serif' font-size='38' font-weight='700'>${label}</text></svg>`;
  return `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`;
}
