const LIST_PAGE_SIZE = 10;

async function fetchAllLessons(role) {
    const all = [];
    let page = 0;
    let totalPages = 1;

    while (page < totalPages && page < 100) {
        const data = role === "teacher"
            ? await listTeacherLessons({ page, size: 50 })
            : await listStudentLessons({ page, size: 50 });

        const meta = lessonPageMeta(data);
        all.push(...meta.content);

        totalPages = meta.totalPages;
        page += 1;
    }

    return all;
}

function listPagerModel(total, current, size = LIST_PAGE_SIZE) {
    const totalPages = Math.max(1, Math.ceil(total / size));
    const page = Math.min(Math.max(1, current), totalPages);
    const pages = [];

    for (let index = 1; index <= totalPages; index += 1) {
        const near = Math.abs(index - page) <= 2;

        if (index === 1 || index === totalPages || near) {
            pages.push(index);
        } else if (pages[pages.length - 1] !== "...") {
            pages.push("...");
        }
    }

    return { page, totalPages, pages, size };
}

function renderListPager(host, model, onPage) {
    if (!host) return;

    host.replaceChildren();
    host.hidden = model.totalPages <= 1;
    if (model.totalPages <= 1) return;

    function button(label, target, current = false, disabled = false, ariaLabel = "") {
        const element = document.createElement("button");
        element.type = "button";
        element.className = `list-page-btn${current ? " active" : ""}`;
        element.textContent = label;
        element.disabled = disabled;

        if (ariaLabel) element.setAttribute("aria-label", ariaLabel);
        if (!disabled && !current) {
            element.addEventListener("click", () => onPage(target));
        }

        host.appendChild(element);
    }

    button("‹", model.page - 1, false, model.page === 1, "Página anterior");

    model.pages.forEach((item) => {
        if (item === "...") {
            const dots = document.createElement("span");
            dots.className = "list-page-dots";
            dots.textContent = "…";
            host.appendChild(dots);
            return;
        }

        button(String(item), item, item === model.page);
    });

    button("›", model.page + 1, false, model.page === model.totalPages, "Próxima página");
}

function renderListStats(host, cards) {
    if (!host) return;

    host.replaceChildren(...cards.map((card) => {
        const box = document.createElement("div");
        box.className = "panel-stat-card";

        const icon = document.createElement("div");
        icon.className = `panel-stat-icon panel-icon-${card.color}`;

        const glyph = document.createElement("i");
        glyph.className = `bx ${card.icon}`;
        glyph.setAttribute("aria-hidden", "true");
        icon.appendChild(glyph);

        const label = document.createElement("span");
        label.className = "panel-stat-label";
        label.textContent = card.label;

        const value = document.createElement("strong");
        value.className = "panel-stat-value";
        value.textContent = String(card.value ?? 0);

        box.append(icon, label, value);
        return box;
    }));
}