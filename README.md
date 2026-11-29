# Indie's Morro Bay Kayak Forecast

A 100% family-friendly Morro Bay kayak forecast dashboard featuring **Indie**, an upbeat, charismatic TV weather presenter with clean, all-ages humor.

- **Live Site (GitHub Pages):** `https://gomce62.github.io/indies-morro-bay-kayak-forecast/`
- **Architecture:** Zero-build static HTML5, Tailwind CSS (CDN), and vanilla ES Modules.
- **Avatar Integration:** Uses `<indie-presenter>` loaded directly from [`https://gomce62.github.io/indie-avatar/src/indie-presenter.js`](https://gomce62.github.io/indie-avatar/src/indie-presenter.js) (no duplicated avatar assets).
- **Project Guidelines:** See [`AGENTS.md`](./AGENTS.md).

## Local Development

Because the page uses `<script type="module">`, serve it over HTTP rather than opening `index.html` via `file://`:

```bash
python3 -m http.server 8080
```

Then open `http://localhost:8080` in your browser.
