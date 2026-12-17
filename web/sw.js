"use strict";

/* Masajidun Web — Offline-ready PWA Service Worker */
const CACHE_NAME = "masajidun-web-v1";
const APP_SHELL = [
  "./",
  "./index.html",
  "./manifest.json",
  "./styles.css",
  "./data.js",
  "./render.js",
  "./app.js",
  "./assets/ic_masajidun_logo.jpg",
  "./assets/img_masjid_dawn.jpg",
  "./assets/img_masjid_twilight.jpg",
  "./fonts/outfit.ttf",
  "./fonts/plus_jakarta_sans.ttf",
  "./fonts/chakra_petch.ttf",
  "./fonts/jetbrains_mono.ttf",
  "./fonts/cinzel.ttf",
  "./fonts/kfgqpc_uthman_taha_naskh.ttf",
  "./fonts/kfgqpc_uthman_taha_naskh_bold.ttf"
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(APP_SHELL))
      .then(() => self.skipWaiting())
      .catch(() => self.skipWaiting())
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(
        keys
          .filter((key) => key.startsWith("masajidun-web-") && key !== CACHE_NAME)
          .map((key) => caches.delete(key))
      ))
      .then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  if (url.pathname.includes("/api/") || url.pathname.includes("/assets/custom_")) return;

  if (req.mode === "navigate") {
    event.respondWith(
      fetch(req)
        .then((resp) => {
          if (resp && resp.ok && resp.type === "basic") {
            const copy = resp.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put("./index.html", copy)).catch(() => {});
          }
          return resp;
        })
        .catch(() => caches.match("./index.html"))
    );
    return;
  }

  const isStaticMedia = url.pathname.includes("/fonts/") || url.pathname.includes("/assets/");
  if (isStaticMedia) {
    event.respondWith(
      caches.match(req).then((cached) => {
        if (cached) return cached;
        return fetch(req).then((resp) => {
          if (resp && resp.ok && resp.type === "basic") {
            const copy = resp.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(req, copy)).catch(() => {});
          }
          return resp;
        });
      })
    );
    return;
  }

  event.respondWith(
    fetch(req)
      .then((resp) => {
        if (resp && resp.ok && resp.type === "basic") {
          const copy = resp.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(req, copy)).catch(() => {});
        }
        return resp;
      })
      .catch(() => caches.match(req))
  );
});
