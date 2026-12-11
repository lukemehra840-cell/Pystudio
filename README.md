# PyStudio — Native Android Universal Developer Studio & Python IDE

PyStudio is a native Android development environment built in **Kotlin** and **Jetpack Compose** featuring a custom Apple-inspired **Liquid Glass** design system (`AGSL RuntimeShader` + `RenderEffect`), an **offline embedded Python 3.12 runtime**, a **12-language universal code editor**, an **embedded HTTP/1.1 + SSE Live Reload server**, a **sandboxed WebView Preview Browser with DevTools**, a **REST API Client**, a **multi-track Coding Academy**, and a **Personal Coding Notebook**.

## Implemented Features

### Branding & Liquid Glass UI
- Custom adaptive launcher icon and animated Liquid Glass splash screen using the project's custom PyStudio logo.
- Custom Liquid Glass optical surfaces (`AGSL RuntimeShader` on Android 13+, graceful fallback on older APIs, `RenderEffect` backdrop blur, reduced-transparency & reduced-motion accessibility modes).
- Floating morphing capsule bottom navigation bar with spring-physics refractive lens + adaptive Navigation Rail & split multi-pane IDE layout for tablets/foldables/DeX.
- 7 built-in themes (`Liquid Glass Dark`, `Liquid Glass Light`, `AMOLED Black`, `VS Code Dark`, `Monokai Pro`, `Dracula`, `Nord Frost`) and 6 accent presets.

### Universal Code Editor & Coding Keyboard 2.0
- First-class editing & syntax highlighting for **Python, HTML5, CSS3, JavaScript ES6+, TypeScript, JSON, Markdown, XML, SVG, YAML, SQL, and TOML**.
- Genuine **VS Code-style Emmet engine** (`!`, `div.container`, `ul>li*5`, `nav>ul>li*4>a`, `section.hero>h1+p+button`, CSS shorthands like `df`, `jcc`, `p16`, `glass`) with live expansion preview and Tab-to-expand.
- HTML5 auto-closing tags, attribute suggestions, project CSS class suggestions, workspace path completions, and real-time diagnostics (duplicate IDs, missing `alt`, unclosed tags, unused Python imports, JS unbalanced braces).
- Visual **CSS3 Studio** (RGBA color picker with WCAG contrast checker, Gradient generator, Box-Shadow builder, Glassmorphism CSS generator).
- **Coding Keyboard 2.0** adapting symbols, snippets, and quick actions to the active language.

### Embedded Offline Python 3.12 Runtime & Debugger
- Real offline Python execution with `stdout`/`stderr` streaming, interactive `input()`, persistent multi-line REPL, traceback tap-to-jump, breakpoints, step-over/continue, variable inspection, and watch expressions.
- Built-in offline stdlib modules (`math`, `random`, `json`, `statistics`, `datetime`, `re`, `os`, `sys`, `collections`, `itertools`, `functools`, `csv`, `time`, `string`, `pathlib`) + PyPI metadata lookup.

### Embedded Localhost Server, Preview Browser & API Client
- Real Kotlin `ServerSocket` **HTTP/1.1 + SSE Live Reload** server (`LocalHttpServerManager`) with live CSS hot-swap, HTML/JS auto-refresh on save, custom port selection, SPA fallback toggle, and live HTTP request logs.
- **Integrated Preview Browser** (`WebBrowserScreen`) powered by an isolated Android `WebView` with Mobile/Desktop User-Agent switching, **Viewport Simulation** presets (Full, 360×740, 390×844, 412×915, 768×1024), and a **Real DevTools Drawer** (live JS Console + JS evaluation, DOM outline inspector, LocalStorage/SessionStorage inspector, and Page Source viewer).
- **REST API Client** (`ApiClientScreen`) powered by OkHttp supporting `GET/POST/PUT/PATCH/DELETE/HEAD/OPTIONS`, custom headers, JSON body editor, pretty-printed JSON responses, latency metrics, and session history.

### Coding Academy 2.0, Coding Notebook, Command Palette & Settings
- Interactive **Coding Academy** across **Python, HTML5, CSS3, and JavaScript** tracks with vertical progress roadmap, XP/streaks (with toggle to disable gamification), **English / Hindi / Hinglish** explanations, hints, real code verification, and automatic mistake logging.
- **Personal Coding Notebook** persisted in Room for notes, reusable code snippets, flashcards with reveal toggle, and auto-logged Academy mistakes.
- Fuzzy-searchable **Command Palette** (`Ctrl+Shift+P` or top-bar button) and searchable **Settings** with interactive **`settings.json`** editor.

## Security Safeguards
- **Loopback-Only Default Server**: Localhost server binds strictly to `127.0.0.1` by default; enabling LAN (`0.0.0.0`) requires explicit confirmation in a warning dialog.
- **Strict Path Confinement**: `LocalHttpServerManager.resolveConfinedFile()` canonicalizes paths and rejects any traversal (`../`, encoded escapes, or out-of-root paths) with `403 Forbidden`.
- **Sandboxed WebView Preview**: Preview `WebView` disables `allowFileAccess` and `allowContentAccess`, never exposes `@JavascriptInterface` bridges, and serves workspace projects exclusively over `http://127.0.0.1:<port>`.
- **Zip-Slip Protection**: ZIP project imports validate canonical target paths inside the app-private project workspace.

## Honest Scope & Known Limitations
- **Native Python C-Extensions & Node.js/npm/Vite/Flask/FastAPI**: PyStudio executes pure-Python 3.12 code offline and serves static/SPA HTML5/CSS3/JS apps natively with Live Reload. External Node.js/npm/Vite/Flask/FastAPI server runtimes and native C-compiled wheels (`numpy`, `pandas`, `torch`) are not bundled in this APK and are clearly marked as unavailable rather than simulated.
- **Viewport Presets**: Phone/tablet sizes in the Preview Browser are CSS viewport simulations inside the native WebView container, not hardware device emulators.
