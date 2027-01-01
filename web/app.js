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
  addDoc,
  serverTimestamp,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import {
  FIREBASE_CONFIG,
  FIRESTORE_DATABASE_ID,
  PHOTO_PRESETS,
  CATEGORIES,
  CONDITIONS,
  SORT_ORDERS,
  ETHIOPIAN_LOCATIONS,
  haversineKm,
  isInsideEthiopia,
  normalizePhone,
  isValidOptionalPhone,
  formatEtb,
  formatDistance,
  formatTime,
  safeText,
  safeImageUrl,
  photoPlaceholder,
} from "./firebase-config.js";

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DATABASE_ID);

// ---- Inline Material Symbols SVGs ----
const ICONS = {
  home: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"/></svg>`,
  mail: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M20 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 4-8 5-8-5V6l8 5 8-5v2z"/></svg>`,
  search: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z"/></svg>`,
  heart: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/></svg>`,
  heartOutline: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/></svg>`,
  person: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z"/></svg>`,
  bell: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M12 22c1.1 0 2-.9 2-2h-4a2 2 0 0 0 2 2zm6-6v-5c0-3.07-1.64-5.64-4.5-6.32V4a1.5 1.5 0 0 0-3 0v.68C7.63 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z"/></svg>`,
  filter: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z"/></svg>`,
  pin: `<svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5A2.5 2.5 0 1 1 12 6.5a2.5 2.5 0 0 1 0 5z"/></svg>`,
  gps: `<svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M12 8c-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4-1.79-4-4-4zm8.94 3A8.994 8.994 0 0 0 13 3.06V1h-2v2.06A8.994 8.994 0 0 0 3.06 11H1v2h2.06A8.994 8.994 0 0 0 11 20.94V23h2v-2.06A8.994 8.994 0 0 0 20.94 13H23v-2h-2.06zM12 19c-3.87 0-7-3.13-7-7s3.13-7 7-7 7 3.13 7 7-3.13 7-7 7z"/></svg>`,
  star: `<svg width="14" height="14" viewBox="0 0 24 24" fill="#F4B400"><path d="M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"/></svg>`,
  starBig: `<svg width="24" height="24" viewBox="0 0 24 24" fill="#F4B400"><path d="M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"/></svg>`,
  starOutlineBig: `<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#9894A8" stroke-width="2"><path d="M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"/></svg>`,
  back: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z"/></svg>`,
  send: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"/></svg>`,
  camera: `<svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor"><path d="M9 2L7.17 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2h-3.17L15 2H9zm3 15c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5z"/></svg>`,
  settings: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M19.14 12.94c.04-.31.06-.63.06-.94s-.02-.63-.06-.94l2.03-1.58a.5.5 0 0 0 .12-.64l-1.92-3.32a.5.5 0 0 0-.61-.22l-2.39.96a7.03 7.03 0 0 0-1.62-.94l-.36-2.54a.48.48 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54a7.03 7.03 0 0 0-1.62.94l-2.39-.96a.5.5 0 0 0-.61.22L2.74 8.84a.49.49 0 0 0 .12.64l2.03 1.58c-.04.31-.06.63-.06.94s.02.63.06.94l-2.03 1.58a.5.5 0 0 0-.12.64l1.92 3.32c.13.22.39.3.61.22l2.39-.96c.5.38 1.04.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.58-.24 1.12-.56 1.62-.94l2.39.96c.22.08.48 0 .61-.22l1.92-3.32a.5.5 0 0 0-.12-.64l-2.01-1.58zM12 15.6A3.6 3.6 0 1 1 12 8.4a3.6 3.6 0 0 1 0 7.2z"/></svg>`,
  logout: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"/></svg>`,
  plus: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"/></svg>`,
  edit: `<svg width="19" height="19" viewBox="0 0 24 24" fill="currentColor"><path d="M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1.003 1.003 0 0 0 0-1.42l-2.34-2.34a1.003 1.003 0 0 0-1.42 0l-1.83 1.83 3.75 3.75 1.84-1.82z"/></svg>`,
  share: `<svg width="19" height="19" viewBox="0 0 24 24" fill="currentColor"><path d="M18 16.08c-.76 0-1.44.3-1.96.77L8.91 12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11c.54.5 1.25.81 2.04.81 1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3c0 .24.04.47.09.7L8.04 9.81C7.5 9.31 6.79 9 6 9c-1.66 0-3 1.34-3 3s1.34 3 3 3c.79 0 1.5-.31 2.04-.81l7.12 4.16c-.05.21-.08.43-.08.65 0 1.61 1.31 2.92 2.92 2.92 1.61 0 2.92-1.31 2.92-2.92s-1.31-2.92-2.92-2.92z"/></svg>`,
  verified: `<svg width="14" height="14" viewBox="0 0 24 24" fill="#0F9D75"><path d="M23 12l-2.44-2.79.34-3.69-3.61-.82-1.89-3.2L12 2.96 8.6 1.5 6.71 4.69 3.1 5.5l.34 3.7L1 12l2.44 2.79-.34 3.7 3.61.82L8.6 22.5 12 21.04l3.4 1.46 1.89-3.2 3.61-.82-.34-3.69L23 12zm-12.91 4.72l-3.8-3.81 1.48-1.48 2.32 2.33 5.85-5.87 1.48 1.48-7.33 7.35z"/></svg>`,
  call: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M6.62 10.79a15.05 15.05 0 0 0 6.59 6.59l2.2-2.2a1 1 0 0 1 1.01-.24c1.12.37 2.33.57 3.58.57a1 1 0 0 1 1 1V20a1 1 0 0 1-1 1A17 17 0 0 1 3 4a1 1 0 0 1 1-1h3.5a1 1 0 0 1 1 1c0 1.25.2 2.45.57 3.57a1 1 0 0 1-.25 1.02l-2.2 2.2z"/></svg>`,
  trash: `<svg width="19" height="19" viewBox="0 0 24 24" fill="currentColor"><path d="M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z"/></svg>`,
  flag: `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M14.4 6L14 4H5v17h2v-7h5.6l.4 2h7V6z"/></svg>`,
  store: `<svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor"><path d="M20 4H4v2h16V4zm1 10v-2l-1-5H4l-1 5v2h1v6h10v-6h4v6h2v-6h1zm-9 4H6v-4h6v4z"/></svg>`,
  cloud: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M19.35 10.04A7.49 7.49 0 0 0 12 4C9.11 4 6.6 5.64 5.35 8.04A5.994 5.994 0 0 0 0 14c0 3.31 2.69 6 6 6h13c2.76 0 5-2.24 5-5 0-2.64-2.05-4.78-4.65-4.96zM10 17l-3.5-3.5 1.41-1.41L10 14.17 15.18 9l1.41 1.41L10 17z"/></svg>`,
  shield: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M12 1L3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4z"/></svg>`,
  pause: `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>`,
  play: `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>`,
  mic: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M12 14c1.66 0 3-1.34 3-3V5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3zm5.91-3c-.49 0-.9.36-.98.85C16.52 14.2 14.47 16 12 16s-4.52-1.8-4.93-4.15c-.08-.49-.49-.85-.98-.85-.61 0-1.09.54-1 1.14.49 3 2.89 5.35 5.91 5.78V20c0 .55.45 1 1 1s1-.45 1-1v-2.08c3.02-.43 5.42-2.78 5.91-5.78.1-.6-.39-1.14-1-1.14z"/></svg>`,
};

const CAT_ICONS = {
  all: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M4 8h4V4H4v4zm6 12h4v-4h-4v4zm-6 0h4v-4H4v4zm0-6h4v-4H4v4zm6 0h4v-4h-4v4zm6-10v4h4V4h-4zm-6 4h4V4h-4v4zm6 6h4v-4h-4v4zm0 6h4v-4h-4v4z"/></svg>`,
  products: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M18 6h-2c0-2.21-1.79-4-4-4S8 3.79 8 6H6c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2zm-6-2c1.1 0 2 .9 2 2h-4c0-1.1.9-2 2-2z"/></svg>`,
  services: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M22.7 19l-9.1-9.1c.9-2.3.4-5-1.5-6.9-2-2-5-2.4-7.4-1.3L9 6 6 9 1.6 4.7C.4 7.1.9 10.1 2.9 12.1c1.9 1.9 4.6 2.4 6.9 1.5l9.1 9.1c.4.4 1 .4 1.4 0l2.3-2.3c.5-.4.5-1.1.1-1.4z"/></svg>`,
  properties: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M17 11V3H7v4H3v14h8v-4h2v4h8V11h-4zM7 19H5v-2h2v2zm0-4H5v-2h2v2zm0-4H5V9h2v2zm4 4H9v-2h2v2zm0-4H9V9h2v2zm0-4H9V5h2v2zm4 8h-2v-2h2v2zm0-4h-2V9h2v2zm0-4h-2V5h2v2zm4 12h-2v-2h2v2zm0-4h-2v-2h2v2z"/></svg>`,
  vehicles: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M18.92 6.01C18.72 5.42 18.16 5 17.5 5h-11c-.66 0-1.21.42-1.42 1.01L3 12v8c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-1h12v1c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-8l-2.08-5.99zM6.5 16c-.83 0-1.5-.67-1.5-1.5S5.67 13 6.5 13s1.5.67 1.5 1.5S7.33 16 6.5 16zm11 0c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zM5 11l1.5-4.5h11L19 11H5z"/></svg>`,
  businesses: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M20 4H4v2h16V4zm1 10v-2l-1-5H4l-1 5v2h1v6h10v-6h4v6h2v-6h1zm-9 4H6v-4h6v4z"/></svg>`,
  jobs: `<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M20 6h-4V4c0-1.11-.89-2-2-2h-4c-1.11 0-2 .89-2 2v2H4c-1.11 0-1.99.89-1.99 2L2 19c0 1.11.89 2 2 2h16c1.11 0 2-.89 2-2V8c0-1.11-.89-2-2-2zm-6 0h-4V4h4v2z"/></svg>`,
};

// ---- Bilingual Strings (mirrors MellaStrings.kt) ----
const COPY = {
  en: {
    greeting: "Selam",
    discover: "Discover",
    searchPlaceholder: "Search products, homes, cars...",
    categories: "Categories",
    seeAll: "See All",
    navHome: "Home",
    navMessages: "Messages",
    navMap: "Radar",
    navSaved: "Saved",
    navStore: "Profile",
    postListing: "Post Listing",
    verified: "Verified Seller",
    featured: "Featured",
    description: "Description",
    reviews: "Reviews",
    writeReview: "Add a quick review...",
    submitReview: "Post Review",
    reportListing: "Report listing",
    callSeller: "Call",
    messageSeller: "Message Seller",
    approxNote: "Approximate area shown to protect exact property coordinates.",
    savedTitle: "Saved Favorites",
    savedEmpty: "Nothing saved yet",
    savedEmptySub: "Tap the heart on any listing to keep it handy here.",
    messagesTitle: "Messages",
    messagesEmpty: "No conversations yet",
    messagesEmptySub: "Tap Message Seller on any listing to start chatting.",
    typeMsg: "Write a message...",
    overview: "Store Overview",
    activeListings: "Active listings",
    avgRating: "Avg rating",
    inboxThreads: "Open chats",
    salesBalance: "Sales & Portfolio",
    recordedSales: "Recorded sales",
    portfolioValue: "Active listing value",
    history: "Sales History",
    myListings: "My Listings",
    createListing: "New Listing",
    editListing: "Edit Listing",
    publishListing: "Publish Listing",
    saveChanges: "Save Changes",
    settings: "Settings",
    logout: "Log Out",
    accountTitle: "Account & Safety",
    syncNotice: "Live cloud sync active with Firebase Firestore. Listings, messages, and profile updates sync in real time across Android and web.",
  },
  am: {
    greeting: "ሰላም",
    discover: "ያስሱ",
    searchPlaceholder: "ምርቶችን፣ ቤቶችን፣ መኪናዎችን ይፈልጉ...",
    categories: "ምድቦች",
    seeAll: "ሁሉንም ይመልከቱ",
    navHome: "መነሻ",
    navMessages: "መልዕክት",
    navMap: "ራዳር",
    navSaved: "የተቀመጡ",
    navStore: "መገለጫ",
    postListing: "ማስታወቂያ ይለጥፉ",
    verified: "የተረጋገጠ ሻጭ",
    featured: "ተለይቶ የቀረበ",
    description: "መግለጫ",
    reviews: "ግምገማዎች",
    writeReview: "ግምገማዎን ይጻፉ...",
    submitReview: "ግምገማ ላክ",
    reportListing: "ሪፖርት አድርግ",
    callSeller: "ይደውሉ",
    messageSeller: "ሻጩን ያናግሩ",
    approxNote: "የንብረቱን ትክክለኛ ቦታ ለመጠበቅ ግምታዊ ሰፈር ብቻ ይታያል።",
    savedTitle: "የተቀመጡ ማስታወቂያዎች",
    savedEmpty: "ምንም የተቀመጠ የለም",
    savedEmptySub: "የሚወዱትን ማስታወቂያ በልብ ምልክት ያስቀምጡ።",
    messagesTitle: "መልዕክቶች",
    messagesEmpty: "ውይይት የለም",
    messagesEmptySub: "ከሻጭ ጋር ለመወያየት በማስታወቂያው ላይ መልዕክት ይላኩ።",
    typeMsg: "መልዕክት ይጻፉ...",
    overview: "የመደብር ማጠቃለያ",
    activeListings: "ንቁ ማስታወቂያዎች",
    avgRating: "አማካይ ደረጃ",
    inboxThreads: "ውይይቶች",
    salesBalance: "ሽያጭ እና ንብረት",
    recordedSales: "የተመዘገቡ ሽያጮች",
    portfolioValue: "የንቁ ማስታወቂያዎች ዋጋ",
    history: "የሽያጭ ታሪክ",
    myListings: "የእኔ ማስታወቂያዎች",
    createListing: "አዲስ ማስታወቂያ",
    editListing: "ማስታወቂያ አርትዕ",
    publishListing: "ማስታወቂያ አትም",
    saveChanges: "ለውጦችን አስቀምጥ",
    settings: "ቅንብሮች",
    logout: "ውጣ",
    accountTitle: "መለያ እና ደህንነት",
    syncNotice: "ከFirebase Firestore ጋር የቀጥታ ደመና ማመሳሰል ነቅቷል። ማስታወቂያዎች እና መልዕክቶች በሁሉም መሳሪያዎች እና ድህረ-ገጽ ላይ በቀጥታ ይመሳሰላሉ።",
  },
};

// ---- App State ----
const state = {
  user: null,
  profile: null,
  lang: localStorage.getItem("mella_lang") === "am" ? "am" : "en",
  tab: "home", // home | messages | map | saved | store
  sub: null,   // null | { type: "detail", listingId } | { type: "chat", convId } | { type: "account" } | { type: "create", listingId? }
  category: "all",
  search: "",
  sort: "nearest",
  maxPrice: null,
  radiusKm: 25,
  activeLoc: ETHIOPIAN_LOCATIONS[0],
  gpsStatus: "prompt",
  gpsCoords: null,
  resolvedShort: null,
  resolvedFull: null,
  expandMyListings: false,
  selectedRadarId: null,
  radarPanX: 0,
  radarPanY: 0,
  reviewRatingDraft: 5,
  listings: [],
  myListings: [],
  favorites: new Set(),
  conversations: [],
  messages: [],
  reviews: [],
  transactions: [],
  notifications: [],
  syncError: null,
  loadingListings: true,
  reportTarget: null,
  formDraft: null,
  voiceListening: false,
};

let speechRec = null;

let unsubs = [];
let unsubChat = null;
let unsubReviews = null;
let radarAnimId = null;
let confirmCallback = null;
let suppressHashSync = false;

const $ = (id) => document.getElementById(id);
const t = () => COPY[state.lang];

function showToast(msg) {
  const el = $("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => el.classList.add("hidden"), 2800);
}

function showConfirm(title, message, okLabel, onConfirm) {
  $("confirm-title").textContent = title;
  $("confirm-message").textContent = message;
  $("btn-confirm-ok").textContent = okLabel || "Confirm";
  confirmCallback = onConfirm;
  $("confirm-modal").classList.remove("hidden");
}

$("btn-confirm-cancel").onclick = () => {
  confirmCallback = null;
  $("confirm-modal").classList.add("hidden");
};
$("btn-confirm-ok").onclick = async () => {
  const fn = confirmCallback;
  confirmCallback = null;
  $("confirm-modal").classList.add("hidden");
  if (fn) {
    try {
      await fn();
    } catch (err) {
      showToast(err?.message || "Action failed.");
    }
  }
};

function setLang(lang) {
  state.lang = lang === "am" ? "am" : "en";
  try { localStorage.setItem("mella_lang", state.lang); } catch (_) {}
}

function localAvatarKey(uid) {
  return `mella_avatar_${uid}`;
}

function getDisplayAvatar() {
  if (!state.user) return "";
  try {
    const local = safeImageUrl(localStorage.getItem(localAvatarKey(state.user.uid)));
    if (local) return local;
  } catch (_) {}
  return safeImageUrl((state.profile && state.profile.avatarUri) || state.user.photoURL || "");
}

function getDisplayName() {
  return (state.profile && state.profile.displayName) ||
    (state.user && (state.user.displayName || state.user.phoneNumber)) ||
    "Mella User";
}

function getOriginCoords() {
  if (state.gpsStatus === "locked" && state.gpsCoords) return state.gpsCoords;
  return [state.activeLoc.lat, state.activeLoc.lng];
}

function getMergedListings() {
  const map = new Map();
  state.listings.forEach((l) => map.set(l.id, l));
  state.myListings.forEach((l) => map.set(l.id, l));
  const [olat, olng] = getOriginCoords();
  return [...map.values()].map((l) => ({
    ...l,
    distanceKm: haversineKm(olat, olng, l.approxLat ?? 9.0, l.approxLng ?? 38.78),
    isFavorite: state.favorites.has(l.id),
  }));
}

function getFilteredListings() {
  const q = state.search.trim().toLowerCase();
  const list = getMergedListings().filter((l) => {
    if (l.status !== "active") return false;
    if (state.category !== "all" && l.categoryKey !== state.category) return false;
    if (state.maxPrice && Number(l.priceEtb || 0) > state.maxPrice) return false;
    if (q) {
      const hay = `${l.titleEn || ""} ${l.titleAm || ""} ${l.subCityEn || ""} ${l.cityEn || ""} ${l.descriptionEn || ""} ${l.ownerName || ""}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  if (state.sort === "nearest") {
    list.sort((a, b) => (b.promoted ? 1 : 0) - (a.promoted ? 1 : 0) || a.distanceKm - b.distanceKm);
  } else if (state.sort === "popular") {
    list.sort((a, b) => (b.ratingAvg || 0) - (a.ratingAvg || 0) || (b.reviewCount || 0) - (a.reviewCount || 0));
  } else if (state.sort === "price_low") {
    list.sort((a, b) => (a.priceEtb || 0) - (b.priceEtb || 0));
  } else if (state.sort === "price_high") {
    list.sort((a, b) => (b.priceEtb || 0) - (a.priceEtb || 0));
  }
  return list;
}

function getRadarListings() {
  return getMergedListings()
    .filter((l) => l.status === "active" && l.distanceKm <= state.radiusKm)
    .sort((a, b) => a.distanceKm - b.distanceKm);
}

// ---- Hash Routing (Back/Forward + Shareable Links) ----
function computeHash() {
  if (state.sub) {
    if (state.sub.type === "detail") return `#listing/${encodeURIComponent(state.sub.listingId)}`;
    if (state.sub.type === "chat") return `#chat/${encodeURIComponent(state.sub.convId)}`;
    if (state.sub.type === "account") return "#account";
    if (state.sub.type === "create") return state.sub.listingId ? `#edit/${encodeURIComponent(state.sub.listingId)}` : "#create";
  }
  return `#${state.tab === "store" ? "profile" : state.tab}`;
}

function syncHash() {
  if (suppressHashSync || !state.user) return;
  const target = computeHash();
  if (window.location.hash !== target) {
    history.pushState(null, "", target);
  }
}

function applyHash() {
  const raw = (window.location.hash || "").replace(/^#/, "");
  suppressHashSync = true;
  if (unsubChat) { unsubChat(); unsubChat = null; }
  if (unsubReviews) { unsubReviews(); unsubReviews = null; }

  if (raw.startsWith("listing/")) {
    const id = decodeURIComponent(raw.slice(8));
    if (id) openDetail(id, false);
  } else if (raw.startsWith("chat/")) {
    const id = decodeURIComponent(raw.slice(5));
    if (id) openChat(id, false);
  } else if (raw.startsWith("edit/")) {
    const id = decodeURIComponent(raw.slice(5));
    if (id) openCreateOrEdit(id, false);
  } else if (raw === "create") {
    openCreateOrEdit(null, false);
  } else if (raw === "account") {
    state.sub = { type: "account" };
    render();
  } else {
    state.sub = null;
    if (raw === "messages") state.tab = "messages";
    else if (raw === "map") state.tab = "map";
    else if (raw === "saved") state.tab = "saved";
    else if (raw === "profile" || raw === "store") state.tab = "store";
    else state.tab = "home";
    render();
  }
  suppressHashSync = false;
}

window.addEventListener("popstate", () => {
  if (state.user) applyHash();
});

// ---- Auth Logic (One-Tap Google Sign-In + Quick Sign-Up without SMS/Email verification) ----
const PENDING_SIGNUP_KEY = "mella_pending_signup";
const ALLOWED_SIGNUP_METHODS = new Set(["google", "phone", "email", "both"]);

function savePendingSignup(data) {
  try { sessionStorage.setItem(PENDING_SIGNUP_KEY, JSON.stringify(data)); } catch (_) {}
}

function consumePendingSignup() {
  try {
    const raw = sessionStorage.getItem(PENDING_SIGNUP_KEY);
    if (!raw) return null;
    sessionStorage.removeItem(PENDING_SIGNUP_KEY);
    return JSON.parse(raw);
  } catch (_) {
    return null;
  }
}

function clearPendingSignup() {
  try { sessionStorage.removeItem(PENDING_SIGNUP_KEY); } catch (_) {}
}

function updateAuthCopy() {
  const am = state.lang === "am";
  $("auth-lang-btn").textContent = am ? "EN" : "አማ";
  $("auth-heading").textContent = am ? "ወደ ሜላ እንኳን በደህና መጡ" : "Welcome to Mella";
  $("auth-sub").textContent = am
    ? "ያለ SMS ኮድ ወይም የኢሜይል ማረጋገጫ በቀላሉ ይመዝገቡ ወይም በአንድ ንኪኪ ይግቡ።"
    : "Sign up easily with your phone number or email — no SMS code or email verification required.";
  $("tab-google").textContent = am ? "ግባ" : "Sign In";
  $("tab-phone").textContent = am ? "ይመዝገቡ" : "Quick Sign Up";
  $("auth-bullet-1").textContent = am ? "በFirebase Firestore የቀጥታ ማመሳሰል" : "Real-time sync across devices & web";
  $("auth-bullet-2").textContent = am ? "የቀጥታ GPS አካባቢ ፍለጋ በኢትዮጵያ" : "Automatic GPS nearby discovery in Ethiopia";
  $("btn-google-signin").textContent = am ? "በGoogle ይግቡ" : "Continue with Google";
  $("btn-switch-phone").textContent = am ? "በስልክ ወይም በኢሜይል ይመዝገቡ" : "New user? Sign up with Phone or Email";
  $("signup-no-verify-note").textContent = am
    ? "የSMS ኮድ ወይም የኢሜይል ማረጋገጫ አያስፈልግም — መረጃዎን አስገብተው ወዲያውኑ ይጀምሩ።"
    : "No SMS code or email verification needed — enter your details to get started right away.";
  $("signup-name-input").placeholder = am ? "ሙሉ ስም *" : "Full name *";
  $("signup-store-input").placeholder = am ? "የመደብር / ንግድ ስም (አማራጭ)" : "Store / Business name (optional)";
  $("signup-phone-input").placeholder = am ? "ስልክ ቁጥር (SMS አይላክም) +251 911 234 567" : "Phone number (no SMS sent) e.g. +251 911 234 567";
  $("signup-email-input").placeholder = am ? "ኢሜይል (ማረጋገጫ አያስፈልግም)" : "Email address (no verification) e.g. name@example.com";
  $("signup-biz-label").textContent = am ? "የንግድ / ሻጭ መለያ" : "Business / Seller account";
  $("btn-quick-signup").textContent = am ? "መለያ ፍጠር እና ቀጥል" : "Save Details & Continue";
  $("signup-helper-note").textContent = am
    ? "Google መግቢያ አንድ ጊዜ ብቻ መለያዎን እና ማስታወቂያዎችዎን ለመጠበቅ ያገለግላል፤ ምንም የSMS ወይም የኢሜይል ኮድ አይላክም።"
    : "One-tap Google sign-in secures your account so your profile and listings stay protected across Android and web — no SMS or email code is sent.";
}

function selectAuthTab(mode) {
  $("auth-error").textContent = "";
  const isSignup = mode === "phone";
  $("tab-google").classList.toggle("active", !isSignup);
  $("tab-phone").classList.toggle("active", isSignup);
  $("panel-google").classList.toggle("hidden", isSignup);
  $("panel-phone").classList.toggle("hidden", !isSignup);
}

$("auth-lang-btn").onclick = () => {
  setLang(state.lang === "en" ? "am" : "en");
  updateAuthCopy();
};
$("tab-google").onclick = () => selectAuthTab("google");
$("tab-phone").onclick = () => selectAuthTab("phone");
$("btn-switch-phone").onclick = () => selectAuthTab("phone");

$("btn-google-signin").onclick = async () => {
  $("auth-error").textContent = "";
  clearPendingSignup();
  try {
    await signInWithPopup(auth, new GoogleAuthProvider());
  } catch (err) {
    $("auth-error").textContent = err?.message || "Google Sign-In failed.";
  }
};

$("panel-phone").onsubmit = async (e) => {
  e.preventDefault();
  $("auth-error").textContent = "";
  const am = state.lang === "am";
  const cleanName = $("signup-name-input").value.trim().slice(0, 80);
  const cleanStore = $("signup-store-input").value.trim().slice(0, 80);
  const rawPhone = $("signup-phone-input").value.trim();
  const digitsOnly = rawPhone.replace(/\D/g, "");
  const hasPhone = digitsOnly.length > 0 && digitsOnly !== "251";
  const normalizedPhone = hasPhone ? normalizePhone(rawPhone) : "";
  const cleanEmail = $("signup-email-input").value.trim().slice(0, 160);
  const isBiz = $("signup-biz-check").checked;

  if (cleanName.length < 2) {
    $("auth-error").textContent = am ? "እባክዎ ሙሉ ስምዎን ያስገቡ።" : "Please enter your full name.";
    return;
  }
  if (!normalizedPhone && !cleanEmail) {
    $("auth-error").textContent = am
      ? "እባክዎ ቢያንስ ስልክ ቁጥር ወይም ኢሜይል ያስገቡ።"
      : "Please enter at least a phone number or an email address.";
    return;
  }
  if (normalizedPhone && !/^\+[1-9]\d{7,14}$/.test(normalizedPhone)) {
    $("auth-error").textContent = am
      ? "ትክክለኛ ስልክ ቁጥር ያስገቡ (ለምሳሌ 0911234567 ወይም +251 911 234 567)።"
      : "Enter a valid phone number (e.g. 0911234567 or +251 911 234 567).";
    return;
  }
  if (cleanEmail && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(cleanEmail)) {
    $("auth-error").textContent = am ? "ትክክለኛ የኢሜይል አድራሻ ያስገቡ።" : "Please enter a valid email address.";
    return;
  }

  const signupMethod = normalizedPhone && cleanEmail ? "both" : normalizedPhone ? "phone" : "email";
  savePendingSignup({
    displayName: cleanName,
    storeName: cleanStore || `${cleanName} Store`.slice(0, 80),
    phoneEt: normalizedPhone.slice(0, 30),
    email: cleanEmail,
    businessAccount: isBiz,
    signupMethod,
  });

  try {
    $("btn-quick-signup").disabled = true;
    await signInWithPopup(auth, new GoogleAuthProvider());
  } catch (err) {
    $("auth-error").textContent = err?.message || "Could not complete sign-up.";
  } finally {
    $("btn-quick-signup").disabled = false;
  }
};

// ---- Real-Time Firestore Bootstrap ----
async function ensureProfileDoc(user) {
  const pending = consumePendingSignup();
  const ref = doc(db, "users", user.uid);
  const snap = await getDoc(ref);
  const authEmail = (user.email || "").trim().slice(0, 160);
  const authPhone = (user.phoneNumber || "").trim().slice(0, 30);

  if (!snap.exists()) {
    const safeName = (pending && pending.displayName) ||
      (user.displayName && user.displayName.trim()) ||
      authPhone ||
      (authEmail ? authEmail.split("@")[0] : "") ||
      "Mella User";
    const safeMethod = (pending && ALLOWED_SIGNUP_METHODS.has(pending.signupMethod)) ? pending.signupMethod : "google";
    await setDoc(ref, {
      userId: user.uid,
      displayName: safeName.slice(0, 80),
      storeName: ((pending && pending.storeName) || `${safeName} Store`).slice(0, 80),
      phoneEt: ((pending && pending.phoneEt) || authPhone).slice(0, 30),
      email: ((pending && pending.email) || authEmail).slice(0, 160),
      avatarUri: (user.photoURL && user.photoURL.length <= 600) ? user.photoURL : "",
      businessAccount: pending ? Boolean(pending.businessAccount) : true,
      signupMethod: safeMethod,
      verified: false,
      verificationStatus: "pending",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } else if (pending) {
    const existing = snap.data() || {};
    const updates = {
      businessAccount: Boolean(pending.businessAccount),
      updatedAt: serverTimestamp(),
    };
    if (pending.displayName) updates.displayName = pending.displayName.slice(0, 80);
    if (pending.storeName) updates.storeName = pending.storeName.slice(0, 80);
    if (pending.phoneEt) updates.phoneEt = pending.phoneEt.slice(0, 30);
    if (pending.email) updates.email = pending.email.slice(0, 160);
    else if (!existing.email && authEmail) updates.email = authEmail;
    if (ALLOWED_SIGNUP_METHODS.has(pending.signupMethod)) updates.signupMethod = pending.signupMethod;
    await updateDoc(ref, updates);
  } else {
    const existing = snap.data() || {};
    if (!existing.email && authEmail) {
      await updateDoc(ref, { email: authEmail, updatedAt: serverTimestamp() });
    }
  }
}

function clearSubscriptions() {
  unsubs.forEach((fn) => { try { fn(); } catch (_) {} });
  unsubs = [];
  if (unsubChat) { try { unsubChat(); } catch (_) {} unsubChat = null; }
  if (unsubReviews) { try { unsubReviews(); } catch (_) {} unsubReviews = null; }
  if (radarAnimId) { cancelAnimationFrame(radarAnimId); radarAnimId = null; }
}

function shouldSkipAutoRender() {
  if (!state.sub) return false;
  // Never wipe active typing in full-screen forms (Create/Edit or Account)
  if (state.sub.type === "create" || state.sub.type === "account") return true;
  return false;
}

function smartRender() {
  renderNav();
  if (shouldSkipAutoRender()) return;
  if (state.sub && state.sub.type === "chat") {
    updateChatMessagesOnly();
    return;
  }
  if (state.sub && state.sub.type === "detail") {
    // Preserve draft review text & focus if user is typing
    const active = document.activeElement;
    if (active && active.id === "review-comment") return;
  }
  if (!state.sub && state.tab === "home") {
    const active = document.activeElement;
    if (active && active.id === "home-search-input") {
      updateHomeGridOnly();
      return;
    }
  }
  render();
}

function startListeners(user) {
  clearSubscriptions();
  state.syncError = null;
  state.loadingListings = true;

  unsubs.push(onSnapshot(
    doc(db, "users", user.uid),
    (snap) => { state.profile = snap.exists() ? snap.data() : null; smartRender(); },
    (err) => { state.syncError = `Profile sync: ${err.message}`; smartRender(); }
  ));

  unsubs.push(onSnapshot(
    query(collection(db, "listings"), where("status", "==", "active")),
    (snap) => {
      state.listings = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      state.loadingListings = false;
      state.syncError = null;
      smartRender();
    },
    (err) => {
      state.loadingListings = false;
      state.syncError = `Listings sync error: ${err.message}`;
      smartRender();
    }
  ));

  unsubs.push(onSnapshot(
    query(collection(db, "listings"), where("ownerId", "==", user.uid)),
    (snap) => { state.myListings = snap.docs.map((d) => ({ id: d.id, ...d.data() })); smartRender(); },
    (err) => showToast("My listings error: " + err.message)
  ));

  unsubs.push(onSnapshot(
    collection(db, "users", user.uid, "favorites"),
    (snap) => { state.favorites = new Set(snap.docs.map((d) => d.id)); smartRender(); }
  ));

  unsubs.push(onSnapshot(
    query(collection(db, "conversations"), where("participantIds", "array-contains", user.uid)),
    (snap) => {
      state.conversations = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => ((b.updatedAt?.toMillis?.() || 0) - (a.updatedAt?.toMillis?.() || 0)));
      smartRender();
    }
  ));

  unsubs.push(onSnapshot(
    collection(db, "users", user.uid, "transactions"),
    (snap) => {
      state.transactions = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => ((b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0)));
      smartRender();
    }
  ));

  unsubs.push(onSnapshot(
    collection(db, "users", user.uid, "notifications"),
    (snap) => {
      state.notifications = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => ((b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0)));
      smartRender();
    }
  ));
}

// ---- GPS + Reverse Geocoding ----
function requestGps() {
  if (!navigator.geolocation) {
    showToast("Geolocation is not supported in this browser.");
    return;
  }
  state.gpsStatus = "searching";
  render();
  navigator.geolocation.getCurrentPosition(
    async (pos) => {
      const lat = pos.coords.latitude;
      const lng = pos.coords.longitude;
      state.gpsCoords = [lat, lng];
      const inside = isInsideEthiopia(lat, lng);
      state.gpsStatus = inside ? "locked" : "outside";
      let shortName = null;
      let fullName = null;
      try {
        const res = await fetch(`https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat}&lon=${lng}&zoom=15`);
        if (res.ok) {
          const data = await res.json();
          const addr = data.address || {};
          shortName = addr.neighbourhood || addr.suburb || addr.quarter || addr.road || addr.city || addr.town;
          const parts = [shortName, addr.city || addr.town || addr.state].filter(Boolean);
          fullName = [...new Set(parts)].join(", ");
        }
      } catch (_) {}
      if (!shortName) {
        const nearest = ETHIOPIAN_LOCATIONS.reduce((best, loc) =>
          haversineKm(lat, lng, loc.lat, loc.lng) < haversineKm(lat, lng, best.lat, best.lng) ? loc : best
        );
        shortName = nearest.areaEn;
        fullName = `${nearest.areaEn}, ${nearest.cityEn}`;
      }
      state.resolvedShort = shortName;
      state.resolvedFull = fullName;
      if (state.sub && state.sub.type === "create" && state.formDraft) {
        state.formDraft.useGps = inside;
        renderCreateOrEdit($("app-main"));
      } else {
        smartRender();
      }
      showToast(inside ? `GPS live: ${fullName}` : `GPS: ${fullName} (outside Ethiopia)`);
    },
    () => {
      state.gpsStatus = "prompt";
      smartRender();
      showToast("Allow location access to discover nearby listings.");
    },
    { enableHighAccuracy: true, timeout: 12000 }
  );
}

// ---- Actions & Navigation ----
async function toggleFavorite(listingId) {
  if (!state.user) return;
  try {
    const ref = doc(db, "users", state.user.uid, "favorites", listingId);
    if (state.favorites.has(listingId)) {
      await deleteDoc(ref);
      showToast("Removed from Saved");
    } else {
      await setDoc(ref, { listingId, savedAt: serverTimestamp() });
      showToast("Saved to Favorites");
    }
  } catch (err) {
    showToast("Could not update saved item: " + err.message);
  }
}

function openDetail(listingId, pushHistory = true) {
  if (unsubReviews) { unsubReviews(); unsubReviews = null; }
  state.reviews = [];
  state.reviewRatingDraft = 5;
  state.sub = { type: "detail", listingId };
  unsubReviews = onSnapshot(
    query(collection(db, "reviews"), where("listingId", "==", listingId)),
    (snap) => {
      state.reviews = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => ((b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0)));
      if (state.sub && state.sub.type === "detail") smartRender();
    },
    (err) => showToast("Reviews error: " + err.message)
  );
  if (pushHistory) syncHash();
  render();
  window.scrollTo(0, 0);
}

function openCreateOrEdit(listingId = null, pushHistory = true) {
  const existing = listingId ? getMergedListings().find((l) => l.id === listingId) : null;
  if (listingId && !existing) {
    state.sub = { type: "create", listingId };
  }
  const presetKeys = PHOTO_PRESETS.map((p) => p.key);
  const existingPhoto = existing ? (existing.photoKey || "coffee") : "coffee";
  const isPreset = presetKeys.includes(existingPhoto);
  const matchLoc = existing
    ? (ETHIOPIAN_LOCATIONS.find((loc) => loc.areaEn === existing.subCityEn) || state.activeLoc)
    : state.activeLoc;

  state.formDraft = {
    existingId: existing ? existing.id : null,
    title: existing ? (existing.titleEn || "") : "",
    description: existing ? (existing.descriptionEn || "") : "",
    price: existing ? String(existing.priceEtb ?? "") : "",
    categoryKey: existing ? (existing.categoryKey || "products") : "products",
    conditionKey: existing ? (existing.conditionKey || "new") : "new",
    locationId: matchLoc.id,
    useGps: existing ? (existing.locationSource === "gps") : (state.gpsStatus === "locked"),
    photoPreset: isPreset ? existingPhoto : "coffee",
    customPhotoUrl: !isPreset && existingPhoto.startsWith("http") ? existingPhoto : "",
    phoneEt: existing ? (existing.phoneEt || "") : ((state.profile && state.profile.phoneEt) || (state.user && state.user.phoneNumber) || ""),
    status: existing ? (existing.status || "active") : "active",
  };
  state.sub = { type: "create", listingId: existing ? existing.id : null };
  if (pushHistory) syncHash();
  render();
  window.scrollTo(0, 0);
}

function openChat(convId, pushHistory = true) {
  if (unsubChat) { unsubChat(); unsubChat = null; }
  state.messages = [];
  state.sub = { type: "chat", convId };

  // Clear unread count when opening a conversation
  const cv = state.conversations.find((c) => c.id === convId);
  if (cv && cv.unreadCount > 0) {
    updateDoc(doc(db, "conversations", convId), { unreadCount: 0 }).catch(() => {});
  }

  unsubChat = onSnapshot(
    collection(db, "conversations", convId, "messages"),
    (snap) => {
      state.messages = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => ((a.createdAt?.toMillis?.() || 0) - (b.createdAt?.toMillis?.() || 0)));
      if (state.sub && state.sub.type === "chat") {
        updateChatMessagesOnly();
      }
    },
    (err) => showToast("Chat sync error: " + err.message)
  );
  if (pushHistory) syncHash();
  render();
}

async function startOrOpenChatForListing(listing) {
  if (!state.user) return;
  const existing = state.conversations.find((c) => c.listingId === listing.id);
  if (existing) {
    openChat(existing.id);
    return;
  }
  try {
    const id = "conv_" + crypto.randomUUID().slice(0, 12).replace(/-/g, "");
    const participants = [...new Set([state.user.uid, listing.ownerId].filter(Boolean))];
    await setDoc(doc(db, "conversations", id), {
      listingId: listing.id,
      listingTitle: (listing.titleEn || "Listing").slice(0, 140),
      buyerId: state.user.uid,
      sellerId: listing.ownerId || state.user.uid,
      participantIds: participants,
      peerName: (listing.ownerName || "Seller").slice(0, 100),
      peerVerified: !!listing.ownerVerified,
      lastMessage: "Started a conversation",
      unreadCount: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    openChat(id);
  } catch (err) {
    showToast("Could not open chat: " + err.message);
  }
}

function closeSub() {
  if (unsubChat) { unsubChat(); unsubChat = null; }
  if (unsubReviews) { unsubReviews(); unsubReviews = null; }
  state.sub = null;
  state.formDraft = null;
  syncHash();
  render();
}

// ---- Render Navigation Shell ----
function renderNav() {
  const c = t();
  const unread = state.conversations.reduce((acc, cv) => acc + (cv.unreadCount || 0), 0);
  const items = [
    { key: "home", label: c.navHome, icon: ICONS.home },
    { key: "messages", label: c.navMessages, icon: ICONS.mail, count: unread },
    { key: "map", label: c.navMap, icon: ICONS.search },
    { key: "saved", label: c.navSaved, icon: ICONS.heart },
    { key: "store", label: c.navStore, icon: ICONS.person, violet: true },
  ];
  const hideBottomNav = !!(state.sub && (state.sub.type === "detail" || state.sub.type === "chat" || state.sub.type === "account" || state.sub.type === "create"));
  $("bottom-nav").classList.toggle("hidden", hideBottomNav);
  $("nav-rail").classList.remove("hidden");

  const buttonsHtml = items.map((it) => {
    const active = state.tab === it.key && !state.sub;
    const cls = `nav-item ${active ? "active" : ""} ${it.violet ? "violet-accent" : ""}`;
    return `
      <button class="${cls}" data-nav="${it.key}" type="button">
        <span class="nav-icon-pill">
          ${it.icon}
          ${it.count > 0 ? `<span class="nav-dot"></span>` : ""}
        </span>
        <span>${safeText(it.label)}</span>
        ${it.count > 0 ? `<span class="nav-badge">${it.count > 99 ? "99+" : it.count}</span>` : ""}
      </button>
    `;
  }).join("");

  const avatar = getDisplayAvatar();
  const name = getDisplayName();

  $("bottom-nav").innerHTML = buttonsHtml;
  $("nav-rail").innerHTML = `
    <button class="rail-brand" id="rail-logo-btn" type="button">
      <img src="logo.png" alt="Mella" />
      <div class="rail-brand-text">
        <strong>Mella</strong>
        <span>${state.lang === "am" ? "ኢትዮጵያ ገበያ" : "Ethiopia Market"}</span>
      </div>
    </button>
    ${buttonsHtml}
    <button class="btn btn-violet rail-post-btn" id="rail-post-btn" type="button">
      ${ICONS.plus}<span>${safeText(c.postListing)}</span>
    </button>
    <div class="rail-spacer"></div>
    <button class="rail-user-btn" id="rail-user-btn" type="button">
      <div class="rail-user-avatar">
        ${avatar ? `<img src="${safeText(avatar)}" alt="${safeText(name)}" />` : safeText(name.slice(0, 1).toUpperCase())}
      </div>
      <div class="rail-user-info">
        <div class="rail-user-name">${safeText(name)}</div>
        <div class="rail-user-sub">${state.profile && state.profile.verified ? "Verified Seller" : "Live Sync"}</div>
      </div>
    </button>
  `;

  document.querySelectorAll("[data-nav]").forEach((btn) => {
    btn.onclick = () => {
      if (unsubChat) { unsubChat(); unsubChat = null; }
      if (unsubReviews) { unsubReviews(); unsubReviews = null; }
      state.sub = null;
      state.formDraft = null;
      state.tab = btn.dataset.nav;
      syncHash();
      render();
      window.scrollTo(0, 0);
    };
  });
  const logoBtn = $("rail-logo-btn");
  if (logoBtn) logoBtn.onclick = () => { state.sub = null; state.tab = "home"; syncHash(); render(); };
  const postBtn = $("rail-post-btn");
  if (postBtn) postBtn.onclick = () => openCreateOrEdit(null);
  const userBtn = $("rail-user-btn");
  if (userBtn) userBtn.onclick = () => { state.sub = null; state.tab = "store"; syncHash(); render(); };
}

function discoveryCardHtml(l) {
  const c = t();
  const title = state.lang === "am" ? (l.titleAm || l.titleEn) : l.titleEn;
  const subCity = state.lang === "am" ? (l.subCityAm || l.subCityEn) : l.subCityEn;
  const unit = state.lang === "am" ? (l.priceUnitAm || l.priceUnitEn || "") : (l.priceUnitEn || "");
  return `
    <div class="discovery-card" data-open-listing="${safeText(l.id)}" role="button" tabindex="0">
      <div class="discovery-img-wrap">
        <img src="${safeText(photoPlaceholder(l.photoKey))}" alt="${safeText(title)}" loading="lazy" decoding="async" />
        ${l.promoted ? `<span class="featured-badge">${safeText(c.featured)}</span>` : ""}
        <button class="fav-circle-btn ${l.isFavorite ? "active" : ""}" data-fav="${safeText(l.id)}" type="button" aria-label="Favorite">
          ${l.isFavorite ? ICONS.heart : ICONS.heartOutline}
        </button>
      </div>
      <div class="discovery-body">
        <div class="discovery-title-row">
          <span class="discovery-title">${safeText(title)}</span>
          <span class="rating-inline">${ICONS.star}${Number(l.ratingAvg || 5).toFixed(1)}</span>
        </div>
        <div class="discovery-price">${safeText(formatEtb(l.priceEtb, state.lang))} ${safeText(unit)}</div>
        <div class="discovery-loc">${ICONS.pin}<span>${safeText(subCity)} · ${safeText(formatDistance(l.distanceKm, state.lang))}</span></div>
      </div>
    </div>
  `;
}

function bindCardEvents() {
  document.querySelectorAll("[data-open-listing]").forEach((el) => {
    el.onclick = () => openDetail(el.dataset.openListing);
  });
  document.querySelectorAll("[data-fav]").forEach((btn) => {
    btn.onclick = (e) => {
      e.stopPropagation();
      toggleFavorite(btn.dataset.fav);
    };
  });
}

function renderHomeGridMarkup() {
  const list = getFilteredListings();
  if (state.loadingListings && list.length === 0) {
    return `<div class="empty-state"><p class="meta">Loading live listings...</p></div>`;
  }
  if (list.length === 0) {
    return `
      <div class="empty-state">
        <div class="empty-circle">${ICONS.search}</div>
        <h3>${state.lang === "am" ? "ምንም አልተገኘም" : "No matches found"}</h3>
        <p>${state.lang === "am" ? "የፍለጋ ርቀቱን ያስፉ ወይም ማጣሪያዎቹን ያጽዱ።" : "Try clearing a filter or posting the first listing in this category."}</p>
        <div style="display:flex; gap:10px; margin-top:14px; flex-wrap:wrap; justify-content:center;">
          <button class="btn btn-outline btn-round" id="btn-empty-reset" type="button" style="color:var(--magenta);">Reset filters</button>
          <button class="btn btn-violet btn-round" id="btn-empty-post" type="button">${ICONS.plus}<span>${safeText(t().postListing)}</span></button>
        </div>
      </div>
    `;
  }
  return `<div class="discovery-grid">${list.map(discoveryCardHtml).join("")}</div>`;
}

function updateHomeGridOnly() {
  const wrap = $("home-results-wrap");
  if (!wrap) return;
  wrap.innerHTML = renderHomeGridMarkup();
  const resetBtn = $("btn-empty-reset");
  if (resetBtn) resetBtn.onclick = () => { state.search = ""; state.category = "all"; state.maxPrice = null; state.radiusKm = 25; render(); };
  const postBtn = $("btn-empty-post");
  if (postBtn) postBtn.onclick = () => openCreateOrEdit(null);
  bindCardEvents();
}

function renderHome(main) {
  const c = t();
  const nearbyCount = getRadarListings().length;
  const unreadNotifs = state.notifications.filter((n) => !n.read).length;
  const areaTitle = state.resolvedShort || (state.lang === "am" ? state.activeLoc.areaAm : state.activeLoc.areaEn);
  const sortLabelObj = SORT_ORDERS.find((s) => s.key === state.sort) || SORT_ORDERS[0];
  const sortLabel = state.lang === "am" ? sortLabelObj.labelAm : sortLabelObj.labelEn;

  let gpsBg = "var(--subtle)", gpsFg = "var(--ink-2)", gpsText = "Tap to enable live GPS nearby search";
  if (state.gpsStatus === "locked") {
    gpsBg = "var(--emerald-soft)"; gpsFg = "var(--teal)";
    gpsText = `GPS Live · ${state.resolvedFull || areaTitle} • ${nearbyCount} nearby`;
  } else if (state.gpsStatus === "outside") {
    gpsBg = "var(--magenta-soft)"; gpsFg = "var(--magenta)";
    gpsText = `GPS: ${state.resolvedFull || "Outside Ethiopia"}`;
  } else if (state.gpsStatus === "searching") {
    gpsText = "Acquiring live GPS signal...";
  }

  main.innerHTML = `
    <div class="screen-inner">
      <div class="home-header">
        <button class="home-brand-btn" id="btn-header-profile" type="button">
          <img src="logo.png" alt="Mella" />
          <span>${safeText(c.greeting)}, ${safeText(getDisplayName())}</span>
        </button>
        <div class="home-header-actions">
          <span class="live-pill"><span class="live-green-dot"></span>Live Sync</span>
          <button class="lang-pill" id="btn-home-lang" type="button">${state.lang === "en" ? "አማ" : "EN"}</button>
          <button class="icon-btn" id="btn-open-notifs" type="button" aria-label="Notifications">
            ${ICONS.bell}
            ${unreadNotifs > 0 ? `<span class="notif-dot"></span>` : ""}
          </button>
        </div>
      </div>

      ${state.syncError ? `<div class="error-banner">${safeText(state.syncError)}</div>` : ""}

      <div class="discover-hero">
        <h1>${safeText(c.discover)} ${safeText(areaTitle)}</h1>
        <button class="gps-pill" id="btn-home-gps" type="button" style="background:${gpsBg}; color:${gpsFg};">
          ${state.gpsStatus === "locked" ? ICONS.gps : ICONS.pin}
          <span>${safeText(gpsText)}</span>
        </button>
      </div>

      <div class="search-row">
        <div class="search-box">
          ${ICONS.search}
          <input id="home-search-input" type="search" placeholder="${safeText(c.searchPlaceholder)}" value="${safeText(state.search)}" />
          <button id="btn-voice-search" class="voice-mic-btn ${state.voiceListening ? "listening" : ""}" type="button" aria-label="${state.lang === "am" ? "በድምጽ ይፈልጉ" : "Voice search"}">${ICONS.mic}</button>
        </div>
        <button class="filter-sq-btn" id="btn-open-filters" type="button" aria-label="Filters">${ICONS.filter}</button>
      </div>

      <div class="section-row"><h2 class="section-title">${safeText(c.categories)}</h2></div>
      <div class="category-strip">
        ${CATEGORIES.map((cat) => `
          <button class="cat-item ${state.category === cat.key ? "selected" : ""}" data-cat="${cat.key}" type="button">
            <div class="cat-ring">
              <div class="cat-circle" style="color:${cat.color};">${CAT_ICONS[cat.key] || CAT_ICONS.all}</div>
            </div>
            <span class="cat-label">${safeText(state.lang === "am" ? cat.labelAm : cat.labelEn)}</span>
          </button>
        `).join("")}
      </div>

      <div class="section-row">
        <button id="btn-sort-cycle" type="button" style="border:none; background:transparent; display:inline-flex; align-items:center; gap:4px; cursor:pointer;">
          <span class="section-title">${safeText(sortLabel)}</span>
          <span style="color:var(--ink-2); font-size:0.9rem;">▾</span>
        </button>
        <button class="btn btn-text" id="btn-see-all" type="button">${safeText(c.seeAll)}</button>
      </div>

      <div id="home-results-wrap">${renderHomeGridMarkup()}</div>
    </div>
    <button class="fab-post" id="fab-home-post" type="button">${ICONS.plus}<span>Post</span></button>
  `;

  $("btn-header-profile").onclick = () => { state.tab = "store"; syncHash(); render(); };
  $("btn-home-lang").onclick = () => { setLang(state.lang === "en" ? "am" : "en"); render(); };
  $("btn-home-gps").onclick = requestGps;
  $("btn-open-filters").onclick = openFilterModal;
  $("btn-open-notifs").onclick = openNotifModal;
  $("btn-see-all").onclick = () => { state.tab = "map"; syncHash(); render(); };
  $("fab-home-post").onclick = () => openCreateOrEdit(null);
  $("btn-sort-cycle").onclick = () => {
    const idx = SORT_ORDERS.findIndex((s) => s.key === state.sort);
    state.sort = SORT_ORDERS[(idx + 1) % SORT_ORDERS.length].key;
    render();
  };
  $("home-search-input").oninput = (e) => {
    state.search = e.target.value;
    updateHomeGridOnly();
  };
  $("btn-voice-search").onclick = () => {
    const SpeechRec = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SpeechRec) {
      showToast(state.lang === "am" ? "በዚህ አሳሽ ላይ የድምጽ ፍለጋ አይደገፍም።" : "Voice search isn't supported in this browser.");
      return;
    }
    if (state.voiceListening && speechRec) {
      try { speechRec.stop(); } catch (_) {}
      return;
    }
    speechRec = new SpeechRec();
    speechRec.lang = state.lang === "am" ? "am-ET" : "en-US";
    speechRec.interimResults = true;
    speechRec.maxAlternatives = 1;
    speechRec.onstart = () => {
      state.voiceListening = true;
      const btn = $("btn-voice-search");
      if (btn) btn.classList.add("listening");
      showToast(state.lang === "am" ? "በአማርኛ እያዳመጠ ነው..." : "Listening in English...");
    };
    speechRec.onresult = (ev) => {
      const transcript = Array.from(ev.results).map((r) => r[0].transcript).join(" ").trim();
      state.search = transcript;
      const input = $("home-search-input");
      if (input) input.value = transcript;
      updateHomeGridOnly();
    };
    speechRec.onerror = (ev) => {
      state.voiceListening = false;
      const btn = $("btn-voice-search");
      if (btn) btn.classList.remove("listening");
      if (ev.error === "not-allowed") {
        showToast(state.lang === "am" ? "የማይክሮፎን ፈቃድ ያስፈልጋል።" : "Allow microphone access to use voice search.");
      } else if (ev.error !== "aborted") {
        showToast(state.lang === "am" ? "አልተሰማም። እንደገና ይሞክሩ።" : "Didn't catch that. Try again.");
      }
    };
    speechRec.onend = () => {
      state.voiceListening = false;
      const btn = $("btn-voice-search");
      if (btn) btn.classList.remove("listening");
    };
    try { speechRec.start(); } catch (_) { state.voiceListening = false; }
  };
  document.querySelectorAll("[data-cat]").forEach((btn) => {
    btn.onclick = () => { state.category = btn.dataset.cat; render(); };
  });
  const resetBtn = $("btn-empty-reset");
  if (resetBtn) resetBtn.onclick = () => { state.search = ""; state.category = "all"; state.maxPrice = null; state.radiusKm = 25; render(); };
  const postBtn = $("btn-empty-post");
  if (postBtn) postBtn.onclick = () => openCreateOrEdit(null);
  bindCardEvents();
}

function renderSaved(main) {
  const c = t();
  const favs = getMergedListings().filter((l) => l.isFavorite);
  main.innerHTML = `
    <div class="screen-inner">
      <h1 class="page-title">${safeText(c.savedTitle)}</h1>
      ${favs.length === 0 ? `
        <div class="empty-state">
          <div class="empty-circle">${ICONS.heartOutline}</div>
          <h3>${safeText(c.savedEmpty)}</h3>
          <p>${safeText(c.savedEmptySub)}</p>
          <button class="btn btn-magenta btn-round" id="btn-saved-explore" type="button" style="margin-top:14px;">Explore listings</button>
        </div>
      ` : `<div class="discovery-grid">${favs.map(discoveryCardHtml).join("")}</div>`}
    </div>
  `;
  const ex = $("btn-saved-explore");
  if (ex) ex.onclick = () => { state.tab = "home"; syncHash(); render(); };
  bindCardEvents();
}

function renderMessages(main) {
  const c = t();
  main.innerHTML = `
    <div class="screen-inner">
      <h1 class="page-title">${safeText(c.messagesTitle)}</h1>
      ${state.conversations.length === 0 ? `
        <div class="empty-state">
          <div class="empty-circle">${ICONS.mail}</div>
          <h3>${safeText(c.messagesEmpty)}</h3>
          <p>${safeText(c.messagesEmptySub)}</p>
        </div>
      ` : `
        <div class="conv-list">
          ${state.conversations.map((cv) => `
            <button class="conv-row" data-conv="${safeText(cv.id)}" type="button">
              <div class="avatar-circle">${safeText((cv.peerName || "?").slice(0, 1).toUpperCase())}</div>
              <div style="flex:1; min-width:0;">
                <div style="display:flex; align-items:center; justify-content:space-between; gap:8px;">
                  <div style="display:flex; align-items:center; gap:4px; font-weight:700; min-width:0;">
                    <span style="white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${safeText(cv.peerName || "Seller")}</span>
                    ${cv.peerVerified ? ICONS.verified : ""}
                  </div>
                  <span class="meta" style="font-size:0.72rem; flex-shrink:0;">${safeText(formatTime(cv.updatedAt))}</span>
                </div>
                <div style="color:var(--magenta); font-size:0.76rem; font-weight:700; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${safeText(cv.listingTitle || "")}</div>
                <div class="meta" style="white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${safeText(cv.lastMessage || "")}</div>
              </div>
              ${cv.unreadCount > 0 ? `<span class="unread-badge">${cv.unreadCount}</span>` : ""}
            </button>
          `).join("")}
        </div>
      `}
    </div>
  `;
  document.querySelectorAll("[data-conv]").forEach((btn) => {
    btn.onclick = () => openChat(btn.dataset.conv);
  });
}

function renderRadar(main) {
  const nearby = getRadarListings();
  const preview = nearby.find((l) => l.id === state.selectedRadarId) || null;
  const locText = state.resolvedFull || (state.lang === "am" ? `${state.activeLoc.areaAm}, ${state.activeLoc.cityAm}` : `${state.activeLoc.areaEn}, ${state.activeLoc.cityEn}`);
  const [olat, olng] = getOriginCoords();

  main.innerHTML = `
    <div class="radar-screen" id="radar-wrap">
      <canvas class="radar-canvas" id="radar-canvas"></canvas>
      <div class="radar-topbar">
        <button class="icon-btn icon-btn-elevated" id="btn-radar-back" type="button" aria-label="Back">${ICONS.back}</button>
        <div class="radar-loc-card">
          <div class="radar-loc-text">
            <div class="radar-loc-label">${ICONS.pin}<span>${nearby.length} nearby • ${state.radiusKm} km</span></div>
            <div class="radar-loc-name">${safeText(locText)}</div>
          </div>
          <button class="btn btn-magenta btn-sm" id="btn-radar-edit" type="button">Edit</button>
        </div>
      </div>

      <div class="radar-radius-row">
        ${[5, 10, 25, 50].map((km) => `
          <button class="radar-radius-chip ${state.radiusKm === km ? "active" : ""}" data-rkm="${km}" type="button">${km} km</button>
        `).join("")}
        ${(state.radarPanX !== 0 || state.radarPanY !== 0) ? `
          <button class="radar-radius-chip" id="btn-radar-recenter" type="button">Center</button>
        ` : ""}
      </div>

      <div class="radar-user-pin" id="radar-user-pin" style="left:50%; top:50%;">${safeText(getDisplayName().slice(0, 1).toUpperCase())}</div>
      <div id="radar-pins-layer"></div>

      <div class="radar-bottom-wrap">
        ${preview ? `
          <div class="radar-preview-card" id="radar-preview-open">
            <img src="${safeText(photoPlaceholder(preview.photoKey))}" alt="${safeText(preview.titleEn)}" />
            <div style="flex:1; min-width:0;">
              <div style="font-weight:800; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${safeText(state.lang === "am" ? (preview.titleAm || preview.titleEn) : preview.titleEn)}</div>
              <div style="color:var(--magenta); font-weight:800; font-size:0.9rem;">${safeText(formatEtb(preview.priceEtb, state.lang))}</div>
              <div class="meta" style="display:flex; align-items:center; gap:4px;">${ICONS.star}<span>${Number(preview.ratingAvg || 5).toFixed(1)} · ${safeText(formatDistance(preview.distanceKm, state.lang))}</span></div>
            </div>
            <button class="icon-btn" id="radar-preview-fav" type="button" style="color:${preview.isFavorite ? "var(--magenta)" : "var(--ink-2)"};">
              ${preview.isFavorite ? ICONS.heart : ICONS.heartOutline}
            </button>
          </div>
        ` : `
          <div class="radar-summary-pill">
            <span class="live-green-dot"></span>
            <span>${nearby.length} listings within ${state.radiusKm} km • Drag map or tap pin</span>
          </div>
        `}
      </div>
    </div>
  `;

  $("btn-radar-back").onclick = () => { state.tab = "home"; syncHash(); render(); };
  $("btn-radar-edit").onclick = openLocationModal;
  document.querySelectorAll("[data-rkm]").forEach((b) => {
    b.onclick = () => { state.radiusKm = parseInt(b.dataset.rkm, 10) || 25; state.radarPanX = 0; state.radarPanY = 0; renderRadar(main); };
  });
  const recenter = $("btn-radar-recenter");
  if (recenter) recenter.onclick = () => { state.radarPanX = 0; state.radarPanY = 0; renderRadar(main); };
  if (preview) {
    $("radar-preview-open").onclick = () => openDetail(preview.id);
    $("radar-preview-fav").onclick = (e) => { e.stopPropagation(); toggleFavorite(preview.id); };
  }

  const wrap = $("radar-wrap");
  const canvas = $("radar-canvas");
  const ctx = canvas.getContext("2d");
  const pinsLayer = $("radar-pins-layer");
  const userPin = $("radar-user-pin");

  function positionPins() {
    const w = wrap.clientWidth;
    const h = wrap.clientHeight;
    const cx = w / 2 + state.radarPanX;
    const cy = h / 2 + state.radarPanY;
    const maxR = Math.min(w, h) * 0.4;
    if (userPin) { userPin.style.left = `${cx}px`; userPin.style.top = `${cy}px`; }

    pinsLayer.innerHTML = nearby.map((item, idx) => {
      const dLat = (item.approxLat ?? olat) - olat;
      const dLng = (item.approxLng ?? olng) - olng;
      let rad = Math.atan2(-dLat, dLng);
      if (Math.abs(dLat) < 0.0005 && Math.abs(dLng) < 0.0005) {
        rad = ((idx * 67 + 25) * Math.PI) / 180;
      } else {
        rad += (idx % 3 - 1) * 0.08;
      }
      const ratio = Math.max(0.24, Math.min(0.95, item.distanceKm / Math.max(1, state.radiusKm)));
      const px = cx + maxR * ratio * Math.cos(rad);
      const py = cy + maxR * ratio * Math.sin(rad);
      return `<button class="radar-pin ${item.id === state.selectedRadarId ? "selected" : ""}" data-pin="${safeText(item.id)}" type="button" style="left:${px}px; top:${py}px;" aria-label="${safeText(item.titleEn)}"><img src="${safeText(photoPlaceholder(item.photoKey))}" alt="" /></button>`;
    }).join("");
    pinsLayer.querySelectorAll("[data-pin]").forEach((p) => {
      p.onclick = (e) => {
        e.stopPropagation();
        state.selectedRadarId = p.dataset.pin;
        renderRadar(main);
      };
    });
  }

  // Drag-to-pan support
  let dragging = false, moved = false, startX = 0, startY = 0, origPanX = 0, origPanY = 0;
  canvas.onpointerdown = (e) => {
    dragging = true; moved = false;
    startX = e.clientX; startY = e.clientY;
    origPanX = state.radarPanX; origPanY = state.radarPanY;
    canvas.setPointerCapture(e.pointerId);
  };
  canvas.onpointermove = (e) => {
    if (!dragging) return;
    const dx = e.clientX - startX;
    const dy = e.clientY - startY;
    if (Math.hypot(dx, dy) > 4) moved = true;
    state.radarPanX = Math.max(-220, Math.min(220, origPanX + dx));
    state.radarPanY = Math.max(-220, Math.min(220, origPanY + dy));
    positionPins();
  };
  canvas.onpointerup = () => {
    if (dragging && !moved && state.selectedRadarId) {
      state.selectedRadarId = null;
      renderRadar(main);
    }
    dragging = false;
  };

  let start = performance.now();
  function draw(now) {
    if (!document.body.contains(canvas)) return;
    const dpr = window.devicePixelRatio || 1;
    const w = wrap.clientWidth;
    const h = wrap.clientHeight;
    if (canvas.width !== w * dpr || canvas.height !== h * dpr) {
      canvas.width = w * dpr;
      canvas.height = h * dpr;
      positionPins();
    }
    ctx.save();
    ctx.scale(dpr, dpr);
    ctx.fillStyle = "#EDEBE6";
    ctx.fillRect(0, 0, w, h);

    const ox = state.radarPanX * 0.65;
    const oy = state.radarPanY * 0.65;

    ctx.fillStyle = "#CDE7C9";
    ctx.beginPath(); ctx.roundRect(w * 0.08 + ox, h * 0.22 + oy, w * 0.26, h * 0.14, 18); ctx.fill();
    ctx.beginPath(); ctx.roundRect(w * 0.65 + ox, h * 0.56 + oy, w * 0.28, h * 0.17, 20); ctx.fill();

    ctx.strokeStyle = "#C8E3F2"; ctx.lineWidth = 18;
    ctx.beginPath(); ctx.moveTo(-40 + ox, h * 0.72 + oy); ctx.lineTo(w + 40 + ox, h * 0.48 + oy); ctx.stroke();

    ctx.strokeStyle = "#F6F5F2"; ctx.lineWidth = 4;
    for (let i = 0; i <= 8; i++) {
      const y = h * (0.1 + i * 0.1) + oy;
      ctx.beginPath(); ctx.moveTo(-80, y); ctx.lineTo(w + 80, y + 28); ctx.stroke();
    }
    for (let j = 0; j <= 6; j++) {
      const x = w * (0.08 + j * 0.15) + ox;
      ctx.beginPath(); ctx.moveTo(x, -80); ctx.lineTo(x - 32, h + 80); ctx.stroke();
    }

    ctx.strokeStyle = "#FFFFFF"; ctx.lineWidth = 13;
    ctx.beginPath(); ctx.moveTo(-80, h * 0.42 + oy); ctx.lineTo(w + 80, h * 0.31 + oy); ctx.stroke();
    ctx.beginPath(); ctx.moveTo(w * 0.38 + ox, -80); ctx.lineTo(w * 0.56 + ox, h + 80); ctx.stroke();

    const cx = w / 2 + state.radarPanX;
    const cy = h / 2 + state.radarPanY;
    const maxR = Math.min(w, h) * 0.4;
    ctx.fillStyle = "rgba(184, 29, 107, 0.13)";
    ctx.beginPath(); ctx.arc(cx, cy, maxR * 0.42, 0, Math.PI * 2); ctx.fill();

    const p = ((now - start) % 2800) / 2800;
    ctx.strokeStyle = `rgba(184, 29, 107, ${(1 - p) * 0.28})`;
    ctx.lineWidth = 3;
    ctx.beginPath(); ctx.arc(cx, cy, maxR * (0.28 + p * 0.72), 0, Math.PI * 2); ctx.stroke();

    ctx.setLineDash([8, 7]);
    ctx.strokeStyle = "rgba(216, 78, 145, 0.65)";
    ctx.lineWidth = 1.6;
    [0.32, 0.56, 0.78, 1.0].forEach((f) => {
      ctx.beginPath(); ctx.arc(cx, cy, maxR * f, 0, Math.PI * 2); ctx.stroke();
    });
    ctx.setLineDash([]);
    ctx.restore();
    radarAnimId = requestAnimationFrame(draw);
  }
  positionPins();
  radarAnimId = requestAnimationFrame(draw);
}

function renderStoreProfile(main) {
  const c = t();
  const name = getDisplayName();
  const storeName = (state.profile && state.profile.storeName) || `${name} Store`;
  const phone = (state.profile && state.profile.phoneEt) || (state.user && state.user.phoneNumber) || "";
  const vStatus = (state.profile && state.profile.verificationStatus) || "pending";
  const isVerified = !!(state.profile && state.profile.verified);
  const avatar = getDisplayAvatar();
  const mine = getMergedListings().filter((l) => l.ownerId === state.user.uid);
  const activeMine = mine.filter((l) => l.status === "active");
  const totalReviews = mine.reduce((acc, l) => acc + Number(l.reviewCount || 0), 0);
  const rated = mine.filter((l) => Number(l.reviewCount || 0) > 0);
  const avgRating = rated.length > 0
    ? (rated.reduce((acc, l) => acc + Number(l.ratingAvg || 5), 0) / rated.length).toFixed(1)
    : "—";
  const txSum = state.transactions.reduce((acc, tx) => acc + Number(tx.amountEtb || 0), 0);
  const portfolioSum = activeMine.reduce((acc, l) => acc + Number(l.priceEtb || 0), 0);
  const shown = state.expandMyListings ? mine : mine.slice(0, 6);

  const verPill = isVerified
    ? `<span class="pill pill-green">${ICONS.verified}${safeText(c.verified)}</span>`
    : vStatus === "rejected"
      ? `<span class="pill pill-danger">Verification Rejected</span>`
      : `<span class="pill pill-amber">Pending Verification</span>`;

  main.innerHTML = `
    <div class="screen-inner">
      <div style="padding:18px 20px 6px;">
        <div class="profile-kicker">${state.lang === "am" ? "መገለጫ እና መደብር" : "PROFILE & STORE"}</div>
        <h1 style="font-size:1.95rem; font-weight:800;">Hi, ${safeText(name)}</h1>
      </div>

      <div class="profile-card">
        <div class="profile-top">
          <button class="profile-avatar-btn" id="btn-pick-avatar" type="button" aria-label="Change profile photo">
            <div class="profile-avatar-circle">
              ${avatar ? `<img src="${safeText(avatar)}" alt="${safeText(name)}" />` : safeText(name.slice(0, 1).toUpperCase())}
            </div>
            <span class="profile-cam-badge">${ICONS.camera}</span>
          </button>
          <div style="flex:1; min-width:0;">
            <div style="font-size:1.2rem; font-weight:800; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${safeText(name)}</div>
            <div class="meta" style="display:flex; align-items:center; gap:5px; margin-top:2px;"><span style="color:var(--violet);">${ICONS.store}</span><span>${safeText(storeName)}</span></div>
            ${phone ? `<div class="meta" style="margin-top:2px;">${safeText(phone)}</div>` : ""}
            <div style="margin-top:6px;">${verPill}</div>
          </div>
        </div>
        <button class="btn btn-text-violet" id="btn-pick-avatar-text" type="button" style="margin-top:8px;">
          ${ICONS.camera}<span>${avatar ? "Change Profile Photo" : "Add Profile Photo"}</span>
        </button>
        <div style="display:flex; gap:10px; margin-top:8px;">
          <button class="btn btn-outline" id="btn-open-settings" type="button" style="flex:1;">${ICONS.settings}<span>${safeText(c.settings)}</span></button>
          <button class="btn btn-outline-danger" id="btn-open-logout" type="button" style="flex:1;">${ICONS.logout}<span>${safeText(c.logout)}</span></button>
        </div>
      </div>

      <div class="section-row"><h2 class="section-title">${safeText(c.overview)}</h2></div>

      <div class="jewel-trio">
        <div class="jewel-card jewel-indigo">
          <div>
            <div class="jewel-val">${activeMine.length}</div>
            <div class="jewel-sub">${mine.length} total posted</div>
          </div>
          <div>
            <div class="jewel-bar"><div style="width:${mine.length ? Math.round((activeMine.length / mine.length) * 100) : 0}%; background:var(--magenta);"></div></div>
            <div class="jewel-label">${safeText(c.activeListings)}</div>
          </div>
        </div>
        <div class="jewel-card jewel-teal">
          <div>
            <div class="jewel-val">${safeText(avgRating)}</div>
            <div class="jewel-sub">${totalReviews} reviews</div>
          </div>
          <div>
            <div class="jewel-bar"><div style="width:${rated.length ? 85 : 10}%; background:#fff;"></div></div>
            <div class="jewel-label">${safeText(c.avgRating)}</div>
          </div>
        </div>
        <div class="jewel-card jewel-violet">
          <div>
            <div class="jewel-val">${state.conversations.length}</div>
            <div class="jewel-sub">${state.favorites.size} saved</div>
          </div>
          <div>
            <div class="jewel-bar"><div style="width:${Math.min(100, state.conversations.length * 20)}%; background:var(--magenta);"></div></div>
            <div class="jewel-label">${safeText(c.inboxThreads)}</div>
          </div>
        </div>
      </div>

      <div class="earnings-card">
        <h2 class="section-title">${safeText(c.salesBalance)}</h2>
        <div style="display:flex; justify-content:space-between; align-items:center; margin-top:8px;">
          <span class="meta">${safeText(c.recordedSales)} (${state.transactions.length})</span>
          <strong>${safeText(formatEtb(txSum, state.lang))}</strong>
        </div>
        <div class="earnings-sub-box">
          <div>
            <div style="color:var(--violet); font-size:0.78rem; font-weight:700;">${safeText(c.portfolioValue)}</div>
            <div style="font-size:1.3rem; font-weight:800; margin-top:4px;">${safeText(formatEtb(portfolioSum, state.lang))}</div>
          </div>
          <span class="pill pill-violet">${activeMine.length} live</span>
        </div>
      </div>

      <div style="padding:0 20px;">
        <button class="btn btn-violet" id="btn-new-listing" type="button" style="width:100%; height:52px;">
          ${ICONS.plus}<span>${safeText(c.createListing)}</span>
        </button>
      </div>

      <div class="section-row" style="padding-top:20px;">
        <h2 class="section-title">${safeText(c.history)}</h2>
      </div>
      ${state.transactions.length === 0 ? `<p class="meta" style="padding:0 20px 10px;">Completed sales will appear here in real time.</p>` : state.transactions.map((tx) => `
        <div class="history-row">
          <div style="min-width:0;">
            <div style="color:var(--violet); font-weight:700; font-size:0.9rem; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${safeText(tx.title)} · ${safeText(tx.buyerName)}</div>
            <div class="meta" style="font-size:0.76rem;">${safeText(tx.dateLabel || "")}</div>
          </div>
          <strong style="font-size:0.9rem;">${safeText(formatEtb(tx.amountEtb, state.lang))}</strong>
        </div>
      `).join("")}

      <div class="my-listings-sheet">
        <div class="sheet-handle"></div>
        <button id="btn-toggle-my-grid" type="button" style="width:100%; border:none; background:transparent; display:flex; align-items:center; justify-content:space-between; cursor:pointer; text-align:left;">
          <div>
            <h2 style="font-size:1.35rem; font-weight:800;">${safeText(c.myListings)}</h2>
            <p class="meta">${mine.length === 0 ? "Publish your first listing above." : "Tap any item to view, edit, pause, or delete."}</p>
          </div>
          <span class="pill pill-violet" style="font-size:0.95rem; padding:6px 14px;">${mine.length}</span>
        </button>
        ${mine.length > 0 ? `
          <div class="seller-grid">
            ${shown.map((l) => `
              <button class="seller-scrim-card" data-open-listing="${safeText(l.id)}" type="button">
                <img src="${safeText(photoPlaceholder(l.photoKey))}" alt="${safeText(l.titleEn)}" loading="lazy" />
                ${l.status !== "active" ? `<span class="seller-status-badge" style="background:${l.status === "paused" ? "#f59e0b" : "#e04f5f"}; color:#fff;">${safeText(l.status)}</span>` : ""}
                <div class="seller-scrim-overlay">
                  <div style="font-weight:700; font-size:0.86rem; line-height:1.2; margin-bottom:4px;">${safeText(state.lang === "am" ? (l.titleAm || l.titleEn) : l.titleEn)}</div>
                  <div style="display:flex; justify-content:space-between; align-items:center; font-size:0.78rem;">
                    <strong>${safeText(formatEtb(l.priceEtb, state.lang))}</strong>
                    <span style="display:inline-flex; align-items:center; gap:2px;">${ICONS.star}${Number(l.ratingAvg || 5).toFixed(1)}</span>
                  </div>
                </div>
              </button>
            `).join("")}
          </div>
          ${mine.length > 6 ? `<button class="btn btn-outline btn-round" id="btn-expand-mine" type="button" style="width:100%; margin-top:14px;">${state.expandMyListings ? "Show less" : `Show all ${mine.length} listings`}</button>` : ""}
        ` : ""}
      </div>
    </div>
  `;

  $("btn-pick-avatar").onclick = () => $("avatar-file-input").click();
  $("btn-pick-avatar-text").onclick = () => $("avatar-file-input").click();
  $("btn-open-settings").onclick = () => { state.sub = { type: "account" }; syncHash(); render(); window.scrollTo(0, 0); };
  $("btn-open-logout").onclick = () => showConfirm(
    "Log Out of Mella?",
    "You can sign back in anytime. Your saved listings and store settings stay intact.",
    "Log Out",
    () => signOut(auth)
  );
  $("btn-new-listing").onclick = () => openCreateOrEdit(null);
  $("btn-toggle-my-grid").onclick = () => { state.expandMyListings = !state.expandMyListings; render(); };
  const expBtn = $("btn-expand-mine");
  if (expBtn) expBtn.onclick = () => { state.expandMyListings = !state.expandMyListings; render(); };
  bindCardEvents();
}

function renderCreateOrEdit(main) {
  const c = t();
  const d = state.formDraft || {
    existingId: null, title: "", description: "", price: "", categoryKey: "products",
    conditionKey: "new", locationId: state.activeLoc.id, useGps: state.gpsStatus === "locked",
    photoPreset: "coffee", customPhotoUrl: "", phoneEt: (state.profile && state.profile.phoneEt) || "", status: "active",
  };
  state.formDraft = d;
  const previewSrc = d.customPhotoUrl && d.customPhotoUrl.startsWith("http")
    ? d.customPhotoUrl
    : photoPlaceholder(d.photoPreset);
  const selectedLoc = ETHIOPIAN_LOCATIONS.find((x) => x.id === d.locationId) || state.activeLoc;
  const hasGps = state.gpsStatus === "locked" && state.gpsCoords;

  main.innerHTML = `
    <div class="screen-inner">
      <div class="sub-topbar">
        <button class="icon-btn" id="btn-create-back" type="button" aria-label="Back">${ICONS.back}</button>
        <h2 style="font-size:1.2rem; font-weight:800;">${safeText(d.existingId ? c.editListing : c.createListing)}</h2>
      </div>

      <form id="full-listing-form" class="create-page-body">
        <div>
          <span class="field-label">Listing Photo</span>
          <div class="photo-preview-box">
            <img id="create-photo-preview" src="${safeText(previewSrc)}" alt="Preview" />
          </div>
          <div class="photo-thumb-row" style="margin-top:10px;">
            ${PHOTO_PRESETS.map((p) => `
              <button class="photo-thumb ${!d.customPhotoUrl && d.photoPreset === p.key ? "active" : ""}" data-preset="${p.key}" type="button">
                <img src="${p.src}" alt="${safeText(p.labelEn)}" />
                <span>${safeText(state.lang === "am" ? p.labelAm : p.labelEn)}</span>
              </button>
            `).join("")}
          </div>
          <input id="cf-custom-url" class="input" type="url" maxlength="600" placeholder="Or paste an https:// image URL (optional)" value="${safeText(d.customPhotoUrl)}" style="margin-top:10px;" />
        </div>

        <div class="card" style="display:flex; justify-content:space-between; align-items:center; gap:12px; padding:14px;">
          <div style="display:flex; align-items:center; gap:10px; min-width:0;">
            <span style="color:${d.useGps ? "var(--emerald)" : "var(--magenta)"};">${ICONS.gps}</span>
            <div style="min-width:0;">
              <div style="font-weight:700; font-size:0.9rem;">Auto-tag with real-time GPS</div>
              <div class="meta">${hasGps ? safeText(state.resolvedFull || "GPS Locked") : "Tap Refresh to lock your neighborhood"}</div>
            </div>
          </div>
          <div style="display:flex; align-items:center; gap:8px;">
            ${!hasGps ? `<button class="btn btn-outline btn-sm" id="btn-cf-gps" type="button">Refresh</button>` : ""}
            <input id="cf-use-gps" type="checkbox" ${d.useGps ? "checked" : ""} style="width:20px; height:20px; accent-color:var(--emerald);" />
          </div>
        </div>

        <div>
          <span class="field-label">Category</span>
          <div class="chips">
            ${CATEGORIES.filter((x) => x.key !== "all").map((cat) => `
              <button class="chip ${d.categoryKey === cat.key ? "active" : ""}" data-cf-cat="${cat.key}" type="button">${safeText(state.lang === "am" ? cat.labelAm : cat.labelEn)}</button>
            `).join("")}
          </div>
        </div>

        ${d.categoryKey === "properties" ? `
          <div class="sync-banner">${ICONS.shield}<span>${safeText(c.approxNote)}</span></div>
        ` : ""}

        <div>
          <label class="field-label" for="cf-title">Title</label>
          <input id="cf-title" class="input" maxlength="120" required placeholder="e.g. Organic Yirgacheffe Coffee 5kg" value="${safeText(d.title)}" />
        </div>

        <div class="form-row">
          <div>
            <label class="field-label" for="cf-price">Price (ETB)</label>
            <input id="cf-price" class="input" type="number" min="0" required placeholder="e.g. 4500" value="${safeText(d.price)}" />
          </div>
          <div>
            <label class="field-label" for="cf-phone">Phone (+251)</label>
            <input id="cf-phone" class="input" type="tel" maxlength="30" placeholder="+251 911 234 567" value="${safeText(d.phoneEt)}" />
          </div>
        </div>

        <div>
          <span class="field-label">Condition</span>
          <div class="chips">
            ${CONDITIONS.map((cond) => `
              <button class="chip ${d.conditionKey === cond.key ? "active" : ""}" data-cf-cond="${cond.key}" type="button">${safeText(state.lang === "am" ? cond.labelAm : cond.labelEn)}</button>
            `).join("")}
          </div>
        </div>

        <div>
          <span class="field-label">City / Area (${safeText(selectedLoc.areaEn)}, ${safeText(selectedLoc.cityEn)})</span>
          <div class="chips">
            ${ETHIOPIAN_LOCATIONS.map((loc) => `
              <button class="chip ${d.locationId === loc.id ? "active" : ""}" data-cf-loc="${loc.id}" type="button">${safeText(state.lang === "am" ? loc.areaAm : loc.areaEn)}</button>
            `).join("")}
          </div>
        </div>

        ${d.existingId ? `
          <div>
            <span class="field-label">Listing Status</span>
            <div class="chips">
              <button class="chip ${d.status === "active" ? "active" : ""}" data-cf-status="active" type="button">Active (Visible)</button>
              <button class="chip ${d.status === "paused" ? "active" : ""}" data-cf-status="paused" type="button">Paused (Hidden)</button>
            </div>
          </div>
        ` : ""}

        <div>
          <label class="field-label" for="cf-desc">Description</label>
          <textarea id="cf-desc" class="textarea" maxlength="2000" placeholder="Share condition, size, delivery or meetup details...">${safeText(d.description)}</textarea>
        </div>

        <p id="cf-error" style="color:var(--danger); font-size:0.86rem; font-weight:600;"></p>

        <button id="btn-cf-submit" class="btn btn-violet btn-round" type="submit" style="height:54px; width:100%;">
          ${safeText(d.existingId ? c.saveChanges : c.publishListing)}
        </button>
      </form>
    </div>
  `;

  const snapshotInputs = () => {
    d.title = $("cf-title").value;
    d.price = $("cf-price").value;
    d.phoneEt = $("cf-phone").value;
    d.description = $("cf-desc").value;
    d.customPhotoUrl = $("cf-custom-url").value.trim();
    d.useGps = $("cf-use-gps").checked;
  };

  $("btn-create-back").onclick = closeSub;
  const gpsBtn = $("btn-cf-gps");
  if (gpsBtn) gpsBtn.onclick = () => { snapshotInputs(); requestGps(); };

  $("cf-custom-url").oninput = (e) => {
    const val = e.target.value.trim();
    d.customPhotoUrl = val;
    $("create-photo-preview").src = val.startsWith("http") ? val : photoPlaceholder(d.photoPreset);
  };

  document.querySelectorAll("[data-preset]").forEach((b) => {
    b.onclick = () => { snapshotInputs(); d.photoPreset = b.dataset.preset; d.customPhotoUrl = ""; renderCreateOrEdit(main); };
  });
  document.querySelectorAll("[data-cf-cat]").forEach((b) => {
    b.onclick = () => { snapshotInputs(); d.categoryKey = b.dataset.cfCat; renderCreateOrEdit(main); };
  });
  document.querySelectorAll("[data-cf-cond]").forEach((b) => {
    b.onclick = () => { snapshotInputs(); d.conditionKey = b.dataset.cfCond; renderCreateOrEdit(main); };
  });
  document.querySelectorAll("[data-cf-loc]").forEach((b) => {
    b.onclick = () => { snapshotInputs(); d.locationId = b.dataset.cfLoc; d.useGps = false; renderCreateOrEdit(main); };
  });
  document.querySelectorAll("[data-cf-status]").forEach((b) => {
    b.onclick = () => { snapshotInputs(); d.status = b.dataset.cfStatus; renderCreateOrEdit(main); };
  });

  $("full-listing-form").onsubmit = async (e) => {
    e.preventDefault();
    snapshotInputs();
    $("cf-error").textContent = "";

    const title = d.title.trim();
    if (!title) { $("cf-error").textContent = "Please enter a listing title."; return; }
    const priceEtb = Math.max(0, Math.round(Number(d.price || 0)));
    if (!Number.isFinite(priceEtb) || priceEtb > 5000000000) {
      $("cf-error").textContent = "Enter a valid price in ETB.";
      return;
    }
    if (!isValidOptionalPhone(d.phoneEt)) {
      $("cf-error").textContent = "Enter a valid phone number (e.g. +251 911 234 567 or 0911234567).";
      return;
    }
    if (d.customPhotoUrl && (!d.customPhotoUrl.startsWith("https://") && !d.customPhotoUrl.startsWith("http://"))) {
      $("cf-error").textContent = "Custom photo URL must start with https:// or http://.";
      return;
    }

    const loc = ETHIOPIAN_LOCATIONS.find((x) => x.id === d.locationId) || ETHIOPIAN_LOCATIONS[0];
    const useLiveGps = d.useGps && state.gpsStatus === "locked" && state.gpsCoords;
    const [lat, lng] = useLiveGps ? state.gpsCoords : [loc.lat, loc.lng];
    const areaEn = useLiveGps ? (state.resolvedShort || loc.areaEn) : loc.areaEn;
    const areaAm = useLiveGps ? areaEn : loc.areaAm;
    const photoKey = (d.customPhotoUrl || d.photoPreset).slice(0, 600);
    const normPhone = normalizePhone(d.phoneEt).slice(0, 30);

    const common = {
      ownerName: ((state.profile && state.profile.storeName) || (getDisplayName() + " Store")).slice(0, 100),
      categoryKey: d.categoryKey,
      titleEn: title.slice(0, 120),
      titleAm: title.slice(0, 120),
      descriptionEn: d.description.trim().slice(0, 2000),
      descriptionAm: d.description.trim().slice(0, 2000),
      priceEtb,
      priceUnitEn: "",
      priceUnitAm: "",
      conditionKey: d.conditionKey,
      cityEn: loc.cityEn,
      cityAm: loc.cityAm,
      subCityEn: areaEn,
      subCityAm: areaAm,
      approxLat: lat,
      approxLng: lng,
      locationSource: useLiveGps ? "gps" : "manual",
      photoKey,
      phoneEt: normPhone,
      status: d.existingId ? (d.status === "paused" ? "paused" : "active") : "active",
      updatedAt: serverTimestamp(),
    };

    const submitBtn = $("btn-cf-submit");
    submitBtn.disabled = true;
    try {
      if (d.existingId) {
        await updateDoc(doc(db, "listings", d.existingId), common);
        showToast("Listing updated live across Android & Web!");
        openDetail(d.existingId);
      } else {
        const newId = "lst_" + crypto.randomUUID().slice(0, 12).replace(/-/g, "");
        await setDoc(doc(db, "listings", newId), {
          ...common,
          ownerId: state.user.uid,
          ownerVerified: false,
          ratingAvg: 5.0,
          reviewCount: 0,
          promoted: false,
          createdAt: serverTimestamp(),
        });
        showToast("Published live across Android & Web!");
        openDetail(newId);
      }
    } catch (err) {
      $("cf-error").textContent = err?.message || "Could not save listing.";
    } finally {
      submitBtn.disabled = false;
    }
  };
}

function renderDetail(main, listingId) {
  const c = t();
  const l = getMergedListings().find((x) => x.id === listingId);
  if (!l) {
    if (state.loadingListings) {
      main.innerHTML = `<div class="empty-state"><p class="meta">Loading listing...</p></div>`;
      return;
    }
    main.innerHTML = `
      <div class="empty-state">
        <h3>Listing not available</h3>
        <p>This listing may have been paused or removed.</p>
        <button class="btn btn-magenta btn-round" id="btn-missing-back" type="button" style="margin-top:14px;">Back to Home</button>
      </div>
    `;
    $("btn-missing-back").onclick = () => { state.tab = "home"; closeSub(); };
    return;
  }

  const title = state.lang === "am" ? (l.titleAm || l.titleEn) : l.titleEn;
  const desc = state.lang === "am" ? (l.descriptionAm || l.descriptionEn) : l.descriptionEn;
  const subCity = state.lang === "am" ? (l.subCityAm || l.subCityEn) : l.subCityEn;
  const city = state.lang === "am" ? (l.cityAm || l.cityEn) : l.cityEn;
  const cat = CATEGORIES.find((x) => x.key === l.categoryKey) || CATEGORIES[1];
  const cond = CONDITIONS.find((x) => x.key === l.conditionKey) || CONDITIONS[0];
  const isOwner = l.ownerId === state.user.uid;
  const dialNum = (l.phoneEt || "").replace(/[^+\d]/g, "");

  main.innerHTML = `
    <div class="screen-inner">
      <div class="detail-hero">
        <img src="${safeText(photoPlaceholder(l.photoKey))}" alt="${safeText(title)}" decoding="async" />
        <div class="detail-hero-bar">
          <button class="icon-btn icon-btn-elevated" id="btn-detail-back" type="button" aria-label="Back">${ICONS.back}</button>
          <div style="display:flex; gap:8px;">
            <button class="icon-btn icon-btn-elevated" id="btn-detail-share" type="button" aria-label="Share">${ICONS.share}</button>
            ${isOwner ? `<button class="icon-btn icon-btn-elevated" id="btn-detail-edit" type="button" aria-label="Edit">${ICONS.edit}</button>` : ""}
            ${isOwner ? `<button class="icon-btn icon-btn-elevated" id="btn-detail-delete" type="button" style="color:var(--danger);" aria-label="Delete">${ICONS.trash}</button>` : ""}
            <button class="icon-btn icon-btn-elevated" id="btn-detail-fav" type="button" style="color:${l.isFavorite ? "var(--magenta)" : "var(--ink)"};" aria-label="Favorite">
              ${l.isFavorite ? ICONS.heart : ICONS.heartOutline}
            </button>
          </div>
        </div>
      </div>

      <div class="detail-body">
        <div style="display:flex; align-items:center; gap:8px; flex-wrap:wrap;">
          <span class="pill pill-magenta">${safeText(state.lang === "am" ? cat.labelAm : cat.labelEn)}</span>
          <span class="pill pill-subtle">${safeText(state.lang === "am" ? cond.labelAm : cond.labelEn)}</span>
          ${l.status !== "active" ? `<span class="pill pill-danger">${safeText(l.status.toUpperCase())}</span>` : ""}
          ${isOwner ? `
            <button class="btn btn-outline btn-sm" id="btn-detail-toggle-status" type="button">
              ${l.status === "active" ? `${ICONS.pause}<span>Pause</span>` : `${ICONS.play}<span>Activate</span>`}
            </button>
          ` : ""}
          <span class="rating-inline" style="margin-left:auto;">${ICONS.star}${Number(l.ratingAvg || 5).toFixed(1)} (${l.reviewCount || state.reviews.length})</span>
        </div>

        <div>
          <h1 style="font-size:1.6rem; font-weight:800;">${safeText(title)}</h1>
          <div style="color:var(--magenta); font-size:1.4rem; font-weight:800; margin-top:4px;">${safeText(formatEtb(l.priceEtb, state.lang))}</div>
          <div class="meta" style="display:flex; align-items:center; gap:6px; margin-top:8px; flex-wrap:wrap;">
            ${ICONS.pin}<span>${safeText(subCity)}, ${safeText(city)} · ${safeText(formatDistance(l.distanceKm, state.lang))}</span>
            ${l.locationSource === "gps" ? `<span class="pill pill-green" style="padding:2px 8px;">GPS</span>` : ""}
          </div>
        </div>

        ${l.categoryKey === "properties" ? `<div class="sync-banner">${ICONS.shield}<span>${safeText(c.approxNote)}</span></div>` : ""}

        <div class="card" style="display:flex; align-items:center; gap:12px; padding:14px;">
          <div class="avatar-circle">${safeText((l.ownerName || "M").slice(0, 1).toUpperCase())}</div>
          <div style="flex:1; min-width:0;">
            <div style="font-weight:700;">${safeText(l.ownerName || "Mella Seller")}</div>
            <div class="meta">${safeText(l.phoneEt || "No phone provided")}</div>
          </div>
          ${l.ownerVerified ? `<span class="pill pill-green">${ICONS.verified}${safeText(c.verified)}</span>` : ""}
        </div>

        <div>
          <h2 style="font-size:1.15rem; margin-bottom:6px;">${safeText(c.description)}</h2>
          <p class="meta" style="font-size:0.95rem; line-height:1.6; white-space:pre-line;">${safeText(desc || "No description provided.")}</p>
        </div>

        <div>
          <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px; gap:8px;">
            <h2 style="font-size:1.15rem;">${safeText(c.reviews)} (${state.reviews.length})</h2>
            <button class="btn btn-text" id="btn-open-report" type="button" style="color:var(--danger);">${ICONS.flag}<span>${safeText(c.reportListing)}</span></button>
          </div>
          <div class="card" style="display:grid; gap:10px; padding:14px;">
            <div class="star-picker" id="review-star-picker">
              ${[1, 2, 3, 4, 5].map((star) => `
                <button class="star-btn" data-star="${star}" type="button" aria-label="Rate ${star} stars">
                  ${star <= state.reviewRatingDraft ? ICONS.starBig : ICONS.starOutlineBig}
                </button>
              `).join("")}
            </div>
            <textarea id="review-comment" class="textarea" placeholder="${safeText(c.writeReview)}" style="min-height:68px;" maxlength="1000"></textarea>
            <button class="btn btn-magenta btn-round" id="btn-post-review" type="button" style="justify-self:end;">${safeText(c.submitReview)}</button>
          </div>
          <div style="display:grid; gap:10px; margin-top:12px;">
            ${state.reviews.map((r) => `
              <div class="card" style="padding:14px;">
                <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:4px; gap:8px;">
                  <strong>${safeText(r.authorName || "Buyer")}</strong>
                  <div style="display:flex; align-items:center; gap:8px;">
                    <span class="rating-inline">${ICONS.star}${Number(r.rating || 5).toFixed(1)}</span>
                    ${r.authorId === state.user.uid ? `<button class="btn btn-text" data-del-rev="${safeText(r.id)}" type="button" style="color:var(--danger); padding:2px 6px; min-height:28px; font-size:0.78rem;">Delete</button>` : ""}
                  </div>
                </div>
                <p class="meta" style="font-size:0.9rem;">${safeText(r.comment || "")}</p>
              </div>
            `).join("")}
          </div>
        </div>
      </div>

      <div class="detail-cta-bar">
        <div class="detail-cta-inner">
          ${dialNum ? `
            <a class="btn btn-outline btn-round" href="tel:${safeText(dialNum)}" style="flex:0.42; color:var(--magenta);">
              ${ICONS.call}<span>${safeText(c.callSeller)}</span>
            </a>
          ` : ""}
          <button class="btn btn-magenta btn-round" id="btn-msg-seller" type="button" style="flex:${dialNum ? "0.58" : "1"};">
            ${ICONS.mail}<span>${safeText(c.messageSeller)}</span>
          </button>
        </div>
      </div>
    </div>
  `;

  $("btn-detail-back").onclick = closeSub;
  $("btn-detail-fav").onclick = () => toggleFavorite(l.id);
  $("btn-detail-share").onclick = async () => {
    const shareUrl = `${window.location.origin}${window.location.pathname}#listing/${encodeURIComponent(l.id)}`;
    if (navigator.share) {
      try { await navigator.share({ title, text: `${title} — ${formatEtb(l.priceEtb, state.lang)}`, url: shareUrl }); return; } catch (_) {}
    }
    try { await navigator.clipboard.writeText(shareUrl); showToast("Listing link copied!"); }
    catch (_) { showToast(shareUrl); }
  };
  const editBtn = $("btn-detail-edit");
  if (editBtn) editBtn.onclick = () => openCreateOrEdit(l.id);
  const toggleBtn = $("btn-detail-toggle-status");
  if (toggleBtn) toggleBtn.onclick = async () => {
    const next = l.status === "active" ? "paused" : "active";
    try {
      await updateDoc(doc(db, "listings", l.id), { status: next, updatedAt: serverTimestamp() });
      showToast(next === "active" ? "Listing activated" : "Listing paused");
    } catch (err) {
      showToast("Status update failed: " + err.message);
    }
  };
  const delBtn = $("btn-detail-delete");
  if (delBtn) delBtn.onclick = () => showConfirm(
    "Delete Listing?",
    "This removes the listing across both Android and web permanently.",
    "Delete",
    async () => {
      await deleteDoc(doc(db, "listings", l.id));
      showToast("Listing deleted");
      closeSub();
    }
  );
  $("btn-open-report").onclick = () => {
    state.reportTarget = l;
    $("report-reason").value = "";
    $("report-modal").classList.remove("hidden");
  };
  $("btn-msg-seller").onclick = () => startOrOpenChatForListing(l);

  document.querySelectorAll("[data-star]").forEach((btn) => {
    btn.onclick = () => {
      state.reviewRatingDraft = parseInt(btn.dataset.star, 10) || 5;
      document.querySelectorAll("[data-star]").forEach((s) => {
        const val = parseInt(s.dataset.star, 10);
        s.innerHTML = val <= state.reviewRatingDraft ? ICONS.starBig : ICONS.starOutlineBig;
      });
    };
  });
  document.querySelectorAll("[data-del-rev]").forEach((btn) => {
    btn.onclick = () => showConfirm("Delete Review?", "Remove your review from this listing?", "Delete", async () => {
      await deleteDoc(doc(db, "reviews", btn.dataset.delRev));
      showToast("Review deleted");
    });
  });
  $("btn-post-review").onclick = async () => {
    const comment = $("review-comment").value.trim();
    if (!comment) { showToast("Write a short review first."); return; }
    try {
      await addDoc(collection(db, "reviews"), {
        listingId: l.id,
        authorId: state.user.uid,
        authorName: getDisplayName().slice(0, 100),
        rating: Math.max(1, Math.min(5, state.reviewRatingDraft)),
        comment: comment.slice(0, 1000),
        createdAt: serverTimestamp(),
      });
      $("review-comment").value = "";
      state.reviewRatingDraft = 5;
      showToast("Review posted!");
    } catch (err) {
      showToast("Could not post review: " + err.message);
    }
  };
}

function updateChatMessagesOnly() {
  const box = document.querySelector(".chat-messages");
  if (!box) return;
  box.innerHTML = state.messages.length === 0
    ? `<p class="meta" style="text-align:center; margin:auto;">Say hello and ask about this listing.</p>`
    : state.messages.map((m) => `
      <div class="bubble-wrap ${m.senderId === state.user.uid ? "mine" : "theirs"}">
        <div class="bubble ${m.senderId === state.user.uid ? "mine" : "theirs"}">${safeText(m.body || "")}</div>
        <span class="bubble-time">${safeText(formatTime(m.createdAt))}</span>
      </div>
    `).join("");
  box.scrollTop = box.scrollHeight;
}

function renderChat(main, convId) {
  const cv = state.conversations.find((x) => x.id === convId);
  if (!cv) { closeSub(); return; }
  main.innerHTML = `
    <div class="chat-shell">
      <div class="chat-topbar">
        <button class="icon-btn" id="btn-chat-back" type="button" aria-label="Back">${ICONS.back}</button>
        <div class="avatar-circle" style="width:40px; height:40px; font-size:1rem;">${safeText((cv.peerName || "?").slice(0, 1).toUpperCase())}</div>
        <div style="min-width:0; flex:1;">
          <div style="font-weight:700; display:flex; align-items:center; gap:4px;">
            <span>${safeText(cv.peerName || "Seller")}</span>
            ${cv.peerVerified ? ICONS.verified : ""}
          </div>
          <div style="color:var(--magenta); font-size:0.75rem; font-weight:700; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${safeText(cv.listingTitle || "")}</div>
        </div>
      </div>
      <div class="chat-messages"></div>
      <form class="chat-composer" id="chat-form">
        <div class="chat-composer-inner">
          <input id="chat-input" class="input" placeholder="${safeText(t().typeMsg)}" style="border-radius:24px;" maxlength="2000" autocomplete="off" />
          <button class="send-circle-btn" type="submit" aria-label="Send">${ICONS.send}</button>
        </div>
      </form>
    </div>
  `;
  updateChatMessagesOnly();
  $("btn-chat-back").onclick = closeSub;
  $("chat-form").onsubmit = async (e) => {
    e.preventDefault();
    const body = $("chat-input").value.trim();
    if (!body) return;
    $("chat-input").value = "";
    const participants = cv.participantIds || [state.user.uid];
    try {
      await addDoc(collection(db, "conversations", convId, "messages"), {
        conversationId: convId,
        senderId: state.user.uid,
        senderName: getDisplayName().slice(0, 100),
        participantIds: participants,
        body: body.slice(0, 2000),
        createdAt: serverTimestamp(),
      });
      await updateDoc(doc(db, "conversations", convId), {
        lastMessage: body.slice(0, 1000),
        updatedAt: serverTimestamp(),
      });
    } catch (err) {
      showToast("Send failed: " + err.message);
    }
  };
}

function renderAccount(main) {
  const c = t();
  const p = state.profile || {};
  const identity = state.user.email || state.user.phoneNumber || "";
  const vStatus = p.verificationStatus || "pending";
  const vClass = vStatus === "verified" ? "pill-green" : vStatus === "rejected" ? "pill-danger" : "pill-amber";

  main.innerHTML = `
    <div class="screen-inner">
      <div class="sub-topbar">
        <button class="icon-btn" id="btn-acc-back" type="button" aria-label="Back">${ICONS.back}</button>
        <h2 style="font-size:1.25rem; font-weight:800;">${safeText(c.accountTitle)}</h2>
      </div>
      <div style="padding:20px; display:grid; gap:16px; max-width:680px; margin:0 auto;">
        <div class="sync-banner">
          ${ICONS.cloud}
          <div>
            <div style="font-size:0.86rem; font-weight:600;">${safeText(c.syncNotice)}</div>
            ${identity ? `<div class="meta" style="margin-top:4px; color:var(--teal);">${safeText(identity)}</div>` : ""}
          </div>
        </div>

        <div class="card">
          <strong style="display:block; margin-bottom:10px;">Language / ቋንቋ</strong>
          <div class="chips">
            <button class="chip ${state.lang === "en" ? "active" : ""}" id="btn-lang-en" type="button">English</button>
            <button class="chip ${state.lang === "am" ? "active" : ""}" id="btn-lang-am" type="button">አማርኛ</button>
          </div>
        </div>

        <form class="card" id="profile-form" style="display:grid; gap:12px;">
          <div style="display:flex; justify-content:space-between; align-items:center; gap:8px;">
            <strong>Seller Verification Status</strong>
            <span class="pill ${vClass}">${vStatus === "verified" ? ICONS.verified : ""}${safeText(vStatus.toUpperCase())}</span>
          </div>
          <div>
            <label class="field-label" for="p-name">Display Name</label>
            <input id="p-name" class="input" placeholder="Your name" value="${safeText(p.displayName || getDisplayName())}" maxlength="80" required />
          </div>
          <div>
            <label class="field-label" for="p-store">Store Name</label>
            <input id="p-store" class="input" placeholder="Store name" value="${safeText(p.storeName || getDisplayName() + " Store")}" maxlength="80" required />
          </div>
          <div>
            <label class="field-label" for="p-phone">Ethiopian Phone (+251)</label>
            <input id="p-phone" class="input" type="tel" placeholder="+251 911 234 567" value="${safeText(p.phoneEt || state.user.phoneNumber || "")}" maxlength="30" />
          </div>
          <div>
            <label class="field-label" for="p-email">Contact Email</label>
            <input id="p-email" class="input" type="email" placeholder="name@example.com" value="${safeText(p.email || state.user.email || "")}" maxlength="160" />
          </div>
          <label style="display:flex; justify-content:space-between; align-items:center; font-size:0.92rem; padding:4px 0;">
            <span>Business seller profile</span>
            <input id="p-biz" type="checkbox" ${p.businessAccount !== false ? "checked" : ""} style="width:20px; height:20px; accent-color:var(--magenta);" />
          </label>
          <p id="p-error" style="color:var(--danger); font-size:0.84rem; font-weight:600;"></p>
          <button class="btn btn-magenta btn-round" type="submit">${safeText(c.saveChanges)}</button>
        </form>
      </div>
    </div>
  `;

  $("btn-acc-back").onclick = closeSub;
  $("btn-lang-en").onclick = () => { setLang("en"); render(); };
  $("btn-lang-am").onclick = () => { setLang("am"); render(); };
  $("profile-form").onsubmit = async (e) => {
    e.preventDefault();
    $("p-error").textContent = "";
    const rawPhone = $("p-phone").value.trim();
    const rawEmail = $("p-email").value.trim().slice(0, 160);
    if (!isValidOptionalPhone(rawPhone)) {
      $("p-error").textContent = "Enter a valid phone number (e.g. +251 911 234 567 or 0911234567).";
      return;
    }
    if (rawEmail && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(rawEmail)) {
      $("p-error").textContent = "Please enter a valid email address.";
      return;
    }
    try {
      await updateDoc(doc(db, "users", state.user.uid), {
        displayName: $("p-name").value.trim().slice(0, 80) || "Mella User",
        storeName: $("p-store").value.trim().slice(0, 80) || "My Store",
        phoneEt: normalizePhone(rawPhone).slice(0, 30),
        email: rawEmail,
        businessAccount: $("p-biz").checked,
        updatedAt: serverTimestamp(),
      });
      showToast("Profile updated live across Android & Web!");
    } catch (err) {
      $("p-error").textContent = err?.message || "Could not update profile.";
    }
  };
}

function render() {
  if (!state.user) return;
  if (radarAnimId) { cancelAnimationFrame(radarAnimId); radarAnimId = null; }
  renderNav();
  const main = $("app-main");
  if (state.sub) {
    if (state.sub.type === "detail") return renderDetail(main, state.sub.listingId);
    if (state.sub.type === "chat") return renderChat(main, state.sub.convId);
    if (state.sub.type === "account") return renderAccount(main);
    if (state.sub.type === "create") return renderCreateOrEdit(main);
  }
  if (state.tab === "home") return renderHome(main);
  if (state.tab === "messages") return renderMessages(main);
  if (state.tab === "map") return renderRadar(main);
  if (state.tab === "saved") return renderSaved(main);
  if (state.tab === "store") return renderStoreProfile(main);
}

// ---- Modals Wiring ----
function openFilterModal() {
  let tempSort = state.sort;
  $("filter-radius-slider").value = String(state.radiusKm);
  $("filter-radius-val").textContent = `${state.radiusKm} km`;
  $("filter-max-price").value = state.maxPrice ? String(state.maxPrice) : "";
  const drawSort = () => {
    $("filter-sort-chips").innerHTML = SORT_ORDERS.map((s) =>
      `<button class="chip ${tempSort === s.key ? "active" : ""}" data-fsort="${s.key}" type="button">${safeText(state.lang === "am" ? s.labelAm : s.labelEn)}</button>`
    ).join("");
    document.querySelectorAll("[data-fsort]").forEach((b) => {
      b.onclick = () => { tempSort = b.dataset.fsort; drawSort(); };
    });
  };
  drawSort();
  $("filter-radius-slider").oninput = (e) => { $("filter-radius-val").textContent = `${e.target.value} km`; };
  $("btn-apply-filters").onclick = () => {
    state.sort = tempSort;
    state.radiusKm = parseInt($("filter-radius-slider").value, 10) || 25;
    const mp = parseInt($("filter-max-price").value, 10);
    state.maxPrice = mp > 0 ? mp : null;
    $("filter-modal").classList.add("hidden");
    render();
  };
  $("btn-reset-filters").onclick = () => {
    state.sort = "nearest"; state.radiusKm = 25; state.maxPrice = null; state.category = "all"; state.search = "";
    $("filter-modal").classList.add("hidden");
    render();
  };
  $("filter-modal").classList.remove("hidden");
}
$("btn-close-filter").onclick = () => $("filter-modal").classList.add("hidden");

function openNotifModal() {
  const listEl = $("notif-list");
  listEl.innerHTML = state.notifications.length === 0
    ? `<p class="meta" style="text-align:center; padding:18px;">No notifications yet.</p>`
    : state.notifications.map((n) => `
      <div class="card" style="padding:13px; background:${n.read ? "var(--subtle)" : "var(--magenta-soft)"}; border:none;">
        <strong style="display:block; margin-bottom:2px;">${safeText(state.lang === "am" ? (n.titleAm || n.titleEn) : n.titleEn)}</strong>
        <span class="meta">${safeText(state.lang === "am" ? (n.bodyAm || n.bodyEn) : n.bodyEn)}</span>
      </div>
    `).join("");
  $("notif-modal").classList.remove("hidden");
}
$("btn-close-notif").onclick = () => $("notif-modal").classList.add("hidden");
$("btn-mark-all-read").onclick = async () => {
  try {
    const unread = state.notifications.filter((n) => !n.read);
    await Promise.all(unread.map((n) => updateDoc(doc(db, "users", state.user.uid, "notifications", n.id), { read: true })));
    showToast("All notifications marked read");
    $("notif-modal").classList.add("hidden");
  } catch (err) {
    showToast("Error: " + err.message);
  }
};

function openLocationModal() {
  $("loc-radius-slider").value = String(state.radiusKm);
  $("loc-radius-val").textContent = `${state.radiusKm} km`;
  $("loc-radius-slider").oninput = (e) => {
    $("loc-radius-val").textContent = `${e.target.value} km`;
    state.radiusKm = parseInt(e.target.value, 10) || 25;
  };
  $("location-list").innerHTML = ETHIOPIAN_LOCATIONS.map((loc) => `
    <button class="btn ${state.activeLoc.id === loc.id && state.gpsStatus !== "locked" ? "btn-magenta" : "btn-outline"}" data-loc="${loc.id}" type="button" style="justify-content:flex-start;">
      ${ICONS.pin}<span>${safeText(loc.areaEn)}, ${safeText(loc.cityEn)}</span>
    </button>
  `).join("");
  document.querySelectorAll("[data-loc]").forEach((b) => {
    b.onclick = () => {
      state.activeLoc = ETHIOPIAN_LOCATIONS.find((x) => x.id === b.dataset.loc) || ETHIOPIAN_LOCATIONS[0];
      state.gpsStatus = "prompt";
      state.resolvedShort = null;
      state.resolvedFull = null;
      state.radarPanX = 0;
      state.radarPanY = 0;
      $("location-modal").classList.add("hidden");
      render();
    };
  });
  $("location-modal").classList.remove("hidden");
}
$("btn-close-location").onclick = () => { $("location-modal").classList.add("hidden"); render(); };
$("btn-modal-gps").onclick = () => { $("location-modal").classList.add("hidden"); requestGps(); };

$("btn-cancel-report").onclick = () => $("report-modal").classList.add("hidden");
$("btn-submit-report").onclick = async () => {
  const reason = $("report-reason").value.trim();
  if (!reason || !state.reportTarget || !state.user) return;
  try {
    await addDoc(collection(db, "reports"), {
      listingId: state.reportTarget.id,
      listingTitle: (state.reportTarget.titleEn || "Listing").slice(0, 140),
      reason: reason.slice(0, 1000),
      reporterId: state.user.uid,
      reporterName: getDisplayName().slice(0, 100),
      status: "pending",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    $("report-modal").classList.add("hidden");
    showToast("Report sent to Admin Portal");
  } catch (err) {
    showToast("Report failed: " + err.message);
  }
};

// Local-persisted avatar picker (keeps Firestore avatarUri within 600-char rule limit)
$("avatar-file-input").onchange = (e) => {
  const file = e.target.files && e.target.files[0];
  if (!file || !state.user) return;
  if (file.size > 1500000) { showToast("Please pick an image under 1.5 MB."); return; }
  const reader = new FileReader();
  reader.onload = () => {
    try {
      localStorage.setItem(localAvatarKey(state.user.uid), String(reader.result));
      showToast("Profile photo updated!");
      render();
    } catch (_) {
      showToast("Image too large for browser storage.");
    }
  };
  reader.readAsDataURL(file);
};

// ---- Auth State Gate ----
onAuthStateChanged(auth, async (user) => {
  state.user = user;
  if (!user) {
    clearSubscriptions();
    state.sub = null;
    state.formDraft = null;
    $("auth-view").classList.remove("hidden");
    $("app-view").classList.add("hidden");
    updateAuthCopy();
    return;
  }
  $("auth-view").classList.add("hidden");
  $("app-view").classList.remove("hidden");
  try {
    await ensureProfileDoc(user);
  } catch (err) {
    showToast("Profile init notice: " + err.message);
  }
  startListeners(user);
  if (window.location.hash) {
    applyHash();
  } else {
    render();
  }
});
