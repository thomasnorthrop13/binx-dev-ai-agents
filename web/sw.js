const CACHE_NAME = "binx-ai-v1";
const APP_SHELL = ["/", "/assets/moondev.png", "/manifest.json"];

self.addEventListener("install", (event) => {
  event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(APP_SHELL)));
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((names) =>
      Promise.all(names.filter((name) => name.startsWith("binx-ai-") && name !== CACHE_NAME).map((name) => caches.delete(name)))
    )
  );
  self.clients.claim();
});

self.addEventListener("fetch", (event) => {
  if (event.request.method !== "GET") return;

  const requestURL = new URL(event.request.url);
  if (requestURL.origin === self.location.origin && requestURL.pathname === "/health") {
    event.respondWith(fetch(event.request));
    return;
  }

  const appShellRequest =
    requestURL.origin === self.location.origin &&
    APP_SHELL.some((path) => requestURL.pathname === path);

  if (!appShellRequest) return;

  const networkResponse = fetch(event.request).then((response) => {
    if (response.ok) {
      const copy = response.clone();
      return caches.open(CACHE_NAME)
        .then((cache) => cache.put(event.request, copy))
        .then(() => response);
    }
    return response;
  });

  event.waitUntil(networkResponse.catch(() => undefined));
  event.respondWith(
    networkResponse.catch(() => caches.match(event.request))
  );
});
