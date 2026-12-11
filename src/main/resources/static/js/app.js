document.addEventListener("DOMContentLoaded", () => {
    const body = document.body;
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const workspace = document.querySelector(".erp-workspace");

    /* ------------------------------------------------------------------
       Confirmations
       ------------------------------------------------------------------ */
    document.querySelectorAll("[data-confirm]").forEach((element) => {
        element.addEventListener("click", (event) => {
            if (!window.confirm(element.dataset.confirm)) {
                event.preventDefault();
            }
        });
    });

    /* ------------------------------------------------------------------
       Tableaux : étiquettes mobiles + conteneur défilant
       ------------------------------------------------------------------ */
    document.querySelectorAll("table").forEach((table) => {
        const headers = Array.from(table.querySelectorAll("thead th"))
            .map((header) => header.textContent.trim());

        table.querySelectorAll("tbody tr").forEach((row, index) => {
            row.style.setProperty("--r", Math.min(index, 14));
            Array.from(row.cells).forEach((cell, cellIndex) => {
                if (!cell.hasAttribute("colspan") && headers[cellIndex]) {
                    cell.dataset.label = headers[cellIndex];
                }
            });
        });

        let holder = table.parentElement;
        if (holder.classList.contains("table-wrap")) {
            holder.classList.add("table-responsive");
        } else if (!holder.classList.contains("table-responsive")
            && !holder.classList.contains("table-container")
            && !table.classList.contains("erp-table")) {
            holder = document.createElement("div");
            holder.className = "table-responsive";
            table.parentNode.insertBefore(holder, table);
            holder.appendChild(table);
        }

        // Tableaux larges : passage en cartes plus tôt (écrans moyens)
        if (headers.length >= 7 && holder.classList.contains("table-responsive")) {
            holder.classList.add("is-wide");
        }

        // Colonnes Statut / Type : pastilles colorées
        const pillClass = (text) => {
            const t = text.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toUpperCase();
            if (/(VALID|TERMIN|CLOTUR|ENTREE|ACTIF|RETENUE|RECU|COMPLET|ENVOY)/.test(t) && !/INACTIF/.test(t)) return "pill-green";
            if (/(ANNUL|REFUS|ECHEC|SORTIE|INACTIF|REJET)/.test(t)) return "pill-red";
            if (/(TRANSFERT)/.test(t)) return "pill-blue";
            return "pill-amber";
        };
        headers.forEach((header, index) => {
            if (!/^(statut|type)$/i.test(header)) {
                return;
            }
            table.querySelectorAll("tbody tr").forEach((row) => {
                const cell = row.cells[index];
                if (cell && !cell.hasAttribute("colspan") && cell.children.length === 0 && cell.textContent.trim() && cell.textContent.trim() !== "—") {
                    const pill = document.createElement("span");
                    pill.className = `pill ${pillClass(cell.textContent)}`;
                    pill.textContent = cell.textContent.trim();
                    cell.textContent = "";
                    cell.appendChild(pill);
                }
            });
        });

        // Colonne Actions : boutons alignés
        const actionIndex = headers.findIndex((header) => /^actions?$/i.test(header));
        if (actionIndex >= 0) {
            table.querySelectorAll("tbody tr").forEach((row) => {
                const cell = row.cells[actionIndex];
                if (cell && !cell.hasAttribute("colspan") && cell.children.length > 0) {
                    const box = document.createElement("div");
                    box.className = "row-actions";
                    while (cell.firstChild) {
                        box.appendChild(cell.firstChild);
                    }
                    cell.appendChild(box);
                }
            });
        }
    });

    /* ------------------------------------------------------------------
       Formulaires : regroupe boutons et liens finaux dans une barre d'actions
       ------------------------------------------------------------------ */
    document.querySelectorAll(".erp-workspace > form, .erp-workspace > section > form").forEach((form) => {
        if (form.classList.contains("action-form")) {
            return;
        }
        const direct = Array.from(form.children).filter((child) =>
            child.matches("button, input[type='submit'], a"));
        if (direct.length === 0) {
            return;
        }
        const bar = document.createElement("div");
        bar.className = "form-actions";
        direct.forEach((element) => bar.appendChild(element));
        form.appendChild(bar);
    });

    /* ------------------------------------------------------------------
       Navigation latérale
       ------------------------------------------------------------------ */
    const search = document.querySelector(".erp-sb-search input");
    const links = Array.from(document.querySelectorAll(".erp-nav a"));
    const groups = Array.from(document.querySelectorAll(".erp-menu-group"));
    const currentPath = window.location.pathname;

    const activeLink = links
        .map((link) => ({ link, path: new URL(link.href, window.location.origin).pathname }))
        .filter(({ path }) => currentPath === path || currentPath.startsWith(`${path}/`))
        .sort((left, right) => right.path.length - left.path.length)[0]?.link;

    if (activeLink) {
        activeLink.classList.add("is-active");
        activeLink.setAttribute("aria-current", "page");
    }

    search?.addEventListener("input", () => {
        const query = search.value.trim().toLocaleLowerCase("fr");
        links.forEach((link) => {
            link.hidden = !link.textContent.toLocaleLowerCase("fr").includes(query);
        });
        groups.forEach((group) => {
            group.hidden = !group.querySelector("a:not([hidden])");
        });
    });

    search?.addEventListener("keydown", (event) => {
        if (event.key === "Enter") {
            const first = links.find((link) => !link.hidden);
            if (first) {
                window.location.href = first.href;
            }
        }
    });

    // Réduction du menu (bureau), mémorisée
    const storageKey = "erp-sidebar-collapsed";
    try {
        if (window.localStorage.getItem(storageKey) === "1") {
            body.classList.add("sb-collapsed");
        }
    } catch (error) { /* stockage indisponible */ }

    document.querySelector(".erp-collapse")?.addEventListener("click", () => {
        const collapsed = body.classList.toggle("sb-collapsed");
        try {
            window.localStorage.setItem(storageKey, collapsed ? "1" : "0");
        } catch (error) { /* stockage indisponible */ }
    });

    // Menu mobile
    const closeMenu = () => body.classList.remove("sb-open");
    document.querySelector(".erp-burger")?.addEventListener("click", () => body.classList.toggle("sb-open"));
    document.querySelector(".erp-scrim")?.addEventListener("click", closeMenu);

    document.addEventListener("keydown", (event) => {
        const typing = /^(INPUT|TEXTAREA|SELECT)$/.test(document.activeElement?.tagName || "");
        if (event.key === "/" && !typing && search) {
            event.preventDefault();
            body.classList.remove("sb-collapsed");
            search.focus();
        }
        if (event.key === "Escape") {
            closeMenu();
            if (document.activeElement === search) {
                search.value = "";
                search.dispatchEvent(new Event("input"));
                search.blur();
            }
        }
    });

    /* ------------------------------------------------------------------
       Animations d'entrée (index d'échelonnement)
       ------------------------------------------------------------------ */
    if (workspace) {
        Array.from(workspace.children).forEach((child, index) => {
            child.style.setProperty("--i", Math.min(index, 8));
        });
    }
    document.querySelectorAll(".stats, .dashboard-links, .info-grid").forEach((container) => {
        Array.from(container.children).forEach((child, index) => child.style.setProperty("--i", index));
    });

    /* Compteurs animés */
    const animateCount = (element) => {
        const raw = element.textContent.trim();
        if (!/^\d+$/.test(raw)) {
            return;
        }
        const target = parseInt(raw, 10);
        if (reduceMotion || target === 0) {
            return;
        }
        const duration = 900;
        const start = performance.now();
        const tick = (now) => {
            const progress = Math.min((now - start) / duration, 1);
            const eased = 1 - Math.pow(1 - progress, 3);
            element.textContent = Math.round(target * eased).toLocaleString("fr-FR");
            if (progress < 1) {
                requestAnimationFrame(tick);
            } else {
                element.textContent = raw;
            }
        };
        element.textContent = "0";
        requestAnimationFrame(tick);
    };
    document.querySelectorAll(".stat strong, .stat .value").forEach(animateCount);

    /* Halo qui suit le curseur */
    document.querySelectorAll(".stat, .dashboard-links a").forEach((card) => {
        card.addEventListener("pointermove", (event) => {
            const rect = card.getBoundingClientRect();
            card.style.setProperty("--mx", `${event.clientX - rect.left}px`);
            card.style.setProperty("--my", `${event.clientY - rect.top}px`);
        });
    });

    /* ------------------------------------------------------------------
       Transition de page + barre de progression
       ------------------------------------------------------------------ */
    const progress = document.querySelector(".erp-progress");
    const startLeaving = () => {
        workspace?.classList.add("is-leaving");
        if (progress) {
            progress.classList.add("is-running");
        }
    };

    document.addEventListener("click", (event) => {
        const link = event.target.closest("a[href]");
        if (!link || event.defaultPrevented || event.metaKey || event.ctrlKey || event.shiftKey || event.button !== 0) {
            return;
        }
        const href = link.getAttribute("href");
        if (!href || href.startsWith("#") || link.target === "_blank" || link.hasAttribute("download") || link.hasAttribute("data-confirm")) {
            return;
        }
        if (new URL(link.href, window.location.href).origin === window.location.origin) {
            startLeaving();
            closeMenu();
        }
    });

    document.addEventListener("submit", (event) => {
        if (!event.defaultPrevented && !event.target.hasAttribute("onsubmit")) {
            startLeaving();
        }
    });

    // Retour via le cache du navigateur : on remet la page à l'état normal
    window.addEventListener("pageshow", (event) => {
        if (event.persisted) {
            workspace?.classList.remove("is-leaving");
            progress?.classList.remove("is-running");
        }
    });
});

/* ----------------------------------------------------------------------
   Recherche instantanée dans un tableau
   <input data-filter-table="#id-tableau" data-filter-count="#id-compteur">
   ---------------------------------------------------------------------- */
document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll("input[data-filter-table]").forEach((input) => {
        const table = document.querySelector(input.dataset.filterTable);
        if (!table) {
            return;
        }
        const rows = Array.from(table.querySelectorAll("tbody tr:not(.empty-row)"));
        const counter = input.dataset.filterCount ? document.querySelector(input.dataset.filterCount) : null;
        input.addEventListener("input", () => {
            const query = input.value.trim().toLocaleLowerCase("fr");
            let visible = 0;
            rows.forEach((row) => {
                const match = row.textContent.toLocaleLowerCase("fr").includes(query);
                row.hidden = !match;
                if (match) {
                    visible += 1;
                }
            });
            if (counter) {
                counter.textContent = String(visible);
            }
        });
    });
});
