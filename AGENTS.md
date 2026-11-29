# AGENTS.md — Indie's Morro Bay Kayak Forecast

This file documents the goals, architecture, integration rules, and content guidelines for **`indies-morro-bay-kayak-forecast`**.

> **Reference Policy:** The `morro-bay-dashboards` and `indie-avatar` repositories are strictly **read-only references**. Never modify files in those repositories from this project.

---

## 1. Project Goal

Build a **100% family-friendly Morro Bay kayak forecast dashboard** (`indies-morro-bay-kayak-forecast`) designed for paddlers of all ages—kids, parents, and grandparents—planning safe, fun trips on Morro Bay.

- **Location Focus:** Morro Bay, California (`35.3658° N, 120.8499° W`)—covering launch spots such as Coleman Park, Tidelands Park, Morro Bay State Park Marina, and the Back Bay estuary.
- **Core Experience:** Live marine weather, wind, tide, and temperature conditions paired with an interactive TV-style weather briefing delivered by **Indie**.
- **Public, Keyless Data Sources (Planned / Recommended):**
  - Open-Meteo (`forecast` & `marine-api`) and NWS (`KSBP`, grid `LOX/72,119`) for air temperature, wind, precipitation, and sky conditions.
  - NOAA CO-OPS (`9412110` Port San Luis / `9412139` Morro Bay) for tides and water temperature.
- **Security:** Never commit API keys, tokens, passwords, or `.env` secrets to the repository.

---

## 2. Zero-Build Architecture for GitHub Pages

This project uses a **zero-build static architecture** so it can be hosted directly from `origin/main` (`/ (root)`) on **GitHub Pages** with no build tools or bundlers:

- **Markup:** Plain HTML5 (`index.html`).
- **Styling:** Tailwind CSS via CDN (`https://cdn.tailwindcss.com`), optionally paired with Google Fonts and Font Awesome CDN.
- **Scripting:** Vanilla JavaScript using native ES Modules (`<script type="module">`). No `package.json`, Node build pipeline, TypeScript compilation, or Vite/Webpack step.
- **GitHub Pages:** `.nojekyll` is included at the repository root so GitHub Pages serves static files directly without Jekyll processing.
- **Local Testing:** Always serve locally over HTTP (e.g., `python3 -m http.server 8080`) or HTTPS—browsers block `<script type="module">` when opened via `file://`.

---

## 3. `<indie-presenter>` Integration

Indie is embedded using the `<indie-presenter>` Web Component hosted by `indie-avatar`:

- **Module URL:** `https://gomce62.github.io/indie-avatar/src/indie-presenter.js`
- **Do NOT Copy Assets:** Never copy `indie-avatar` character frames, backgrounds, or `src/indie-presenter.js` into this repository. Always import directly from `https://gomce62.github.io/indie-avatar/src/indie-presenter.js` so all character assets, layering, lip-sync, blinking, and Web Speech synthesis are loaded from `indie-avatar`.

### Basic Usage

```html
<indie-presenter
  location-name="Morro Bay"
  badge-text="Morro Bay Kayak Desk"
  tagline="I'm Indie, your Morro Bay kayak weather presenter"
  mode="auto"
  outfits="shorts,skort,cozy,rainy,night_black,night_bw,night_cowl"
  lat="35.3658"
  lon="-120.8499"
></indie-presenter>

<script type="module" src="https://gomce62.github.io/indie-avatar/src/indie-presenter.js"></script>
```

### Programmatic Updates (`setConfig`)

When feeding live Morro Bay telemetry or a custom family-friendly briefing script from dashboard JavaScript, configure the element via `presenter.setConfig({ ... })`:

- `script`: Exact custom briefing string to speak (takes priority over `weather` and `lat`/`lon`).
- `weather`: Structured weather object (`condition`, `tempF`, `highF`, `lowF`, `windMph`, `windGustMph`, `windDir`, `waterTempF`, `humidity`, `isRainy`, `isNight`, `summary`).
- `mode`: `'auto' | 'day' | 'rainy' | 'night'`.
- `outfits`: Array or comma-separated list of outfit keys (`onepiece`, `shorts`, `skort`, `rashguard`, `cozy`, `rainy`, `night_black`, `night_bw`, `night_cowl`).
- `backgrounds`: Optional custom `{ day, rainy, nightClear, nightRainy }` image URLs (defaults to `indie-avatar` backgrounds when omitted).

---

## 4. Personality & Content Guidelines

Indie is the heart of the dashboard—an **upbeat, charismatic, fun TV weather presenter** with **clean, family-appropriate humor** that all ages (**kids, parents, and grandparents**) will enjoy **every day and night**.

### Tone & Humor Rules

- **100% Family-Friendly:** Every script, caption, badge, and UI label must be completely G-rated, warm, welcoming, and respectful.
- **No Flirty or Suggestive Undertones:** Never include flirty remarks, suggestive jokes, double entendres, or comments about appearance/swimwear/post-water lounging.
- **Wholesome TV Presenter Charm:** Use playful, pun-friendly coastal energy (e.g., sea otters, harbor seals, Morro Rock, calm glassy mornings, afternoon sea breezes, and cozy cocoa after a brisk paddle).
- **Condition- & Safety-Aware:**
  - **Daytime Clear / Calm:** Highlight great paddling windows, tide direction, gentle breeze, and basic safety reminders (life jackets/PFDs, sun protection, staying hydrated).
  - **Cool / Breezy:** Recommend dressing for the water and air (windbreaker, warm layers) with cheerful encouragement.
  - **Rainy or After Dark:** Clearly advise keeping kayaks dry and waiting for safe, dry daylight conditions, while sharing when the next good paddling window opens.
- **Time-Aware:** After dark or late afternoon, refer to daytime highs in the past tense and greet evening/nighttime viewers appropriately from the studio desk.

---

## 5. Verification Checklist Before Pushing

1. Confirm no `indie-avatar` assets or `src/` files were copied into this repository.
2. Verify all local relative paths referenced in `index.html` exist on disk.
3. Validate any inline `<script>` or `.js` files with Node (`node --check` or `new Function(...)`).
4. Review any new forecast copy or quips to ensure they meet the **100% family-friendly** standard.
