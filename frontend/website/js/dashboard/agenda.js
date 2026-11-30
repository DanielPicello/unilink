const AGENDA_STATUSES = ["PENDING", "CONFIRMED", "COMPLETION_PENDING", "COMPLETED"];
const AGENDA_WEEKDAYS = ["D", "S", "T", "Q", "Q", "S", "S"];

const agendaCard = document.getElementById("agendaCard");
const agendaLoading = document.getElementById("agendaLoading");
const agendaError = document.getElementById("agendaError");
const agendaForbidden = document.getElementById("agendaForbidden");
const agendaLogin = document.getElementById("agendaLogin");
const agendaMonthLabel = document.getElementById("agendaMonth");
const agendaDays = document.getElementById("agendaDays");
const agendaLegend = document.getElementById("agendaLegend");
const agendaDayList = document.getElementById("agendaDayList");
const panelBars = document.getElementById("panelBars");
const agendaSidebar = document.getElementById("panelSidebar");

const isProfessorAgenda = agendaSidebar?.dataset.panel === "professor";

let agendaLessons = [];
let agendaMonth = "";
let agendaSelectedDay = "";
let agendaBusy = false;

function agendaTodayKey() {
    return lessonLocalDate(new Date());
}

function currentMonthKey() {
    return `${agendaTodayKey().slice(0, 7)}-01`;
}

function setAgendaState(state) {
    [agendaLoading, agendaError, agendaForbidden, agendaLogin].forEach((element) => {
        if (element) element.hidden = true;
    });

    if (agendaCard) {
        agendaCard.hidden = state !== "ready";
    }

    const target = {
        loading: agendaLoading,
        error: agendaError,
        forbidden: agendaForbidden,
        login: agendaLogin,
    }[state];

    if (target) target.hidden = false;
}

async function fetchAgendaLessons() {
    const all = [];
    let page = 0;
    let totalPages = 1;

    while (page < totalPages) {
        const data = isProfessorAgenda
            ? await listTeacherLessons({ page, size: 50 })
            : await listStudentLessons({ page, size: 50 });

        const meta = lessonPageMeta(data);
        all.push(...meta.content);

        totalPages = meta.totalPages;
        page += 1;
    }

    return all
        .filter((lesson) => AGENDA_STATUSES.includes(lesson.status) && lesson.startsAt)
        .sort((a, b) => new Date(a.startsAt) - new Date(b.startsAt));
}

function lessonsByDate() {
    const map = new Map();

    agendaLessons.forEach((lesson) => {
        const key = lessonLocalDate(new Date(lesson.startsAt));
        if (!map.has(key)) map.set(key, []);
        map.get(key).push(lesson);
    });

    map.forEach((list) => {
        list.sort((a, b) => new Date(a.startsAt) - new Date(b.startsAt));
    });

    return map;
}

function defaultSelectedDay(byDate) {
    const monthPrefix = agendaMonth.slice(0, 7);

    if (agendaSelectedDay && agendaSelectedDay.startsWith(monthPrefix)) {
        return agendaSelectedDay;
    }

    const today = agendaTodayKey();
    if (today.startsWith(monthPrefix)) return today;

    const firstWithLessons = [...byDate.keys()]
        .filter((key) => key.startsWith(monthPrefix))
        .sort()[0];

    return firstWithLessons ?? `${monthPrefix}-01`;
}

function legendItem(className, label, count) {
    const item = document.createElement("span");
    const dot = document.createElement("i");
    dot.className = `panel-dot ${className}`;
    item.appendChild(dot);
    item.appendChild(document.createTextNode(` ${label} (${count})`));
    return item;
}

function renderLegend(byDate) {
    if (!agendaLegend) return;

    const monthPrefix = agendaMonth.slice(0, 7);
    const monthLessons = agendaLessons.filter((lesson) =>
        lessonLocalDate(new Date(lesson.startsAt)).startsWith(monthPrefix)
    );

    const confirmed = monthLessons.filter((lesson) => lesson.status === "CONFIRMED").length;
    const pending = monthLessons.filter((lesson) => lesson.status === "PENDING").length;
    const completed = monthLessons.filter((lesson) => lesson.status === "COMPLETED").length;

    agendaLegend.replaceChildren(
        legendItem("panel-dot-blue", "Confirmadas", confirmed),
        legendItem("panel-dot-orange", "Pendentes", pending),
        legendItem("panel-dot-green", "Concluídas", completed)
    );
}

function shiftMonth(delta) {
    const [year, month] = agendaMonth.split("-").map(Number);
    const date = new Date(Date.UTC(year, month - 1 + delta, 1));

    agendaMonth = `${date.getUTCFullYear()}-${String(date.getUTCMonth() + 1).padStart(2, "0")}-01`;
    agendaSelectedDay = "";
    renderAgenda();
}

function renderCalendar(byDate) {
    if (!agendaDays) return;

    const [year, month] = agendaMonth.split("-").map(Number);
    const label = new Intl.DateTimeFormat("pt-BR", {
        timeZone: "UTC",
        month: "long",
        year: "numeric",
    }).format(new Date(Date.UTC(year, month - 1, 1)));

    if (agendaMonthLabel) {
        agendaMonthLabel.textContent = label.charAt(0).toUpperCase() + label.slice(1);
    }

    const firstWeekday = new Date(Date.UTC(year, month - 1, 1)).getUTCDay();
    const daysInMonth = new Date(Date.UTC(year, month, 0)).getUTCDate();
    const today = agendaTodayKey();
    const monthPrefix = agendaMonth.slice(0, 7);

    const cells = [];

    for (let empty = 0; empty < firstWeekday; empty += 1) {
        const blank = document.createElement("span");
        blank.className = "panel-day panel-day-empty";
        cells.push(blank);
    }

    for (let day = 1; day <= daysInMonth; day += 1) {
        const key = `${monthPrefix}-${String(day).padStart(2, "0")}`;
        const lessons = byDate.get(key) ?? [];

        const cell = document.createElement("span");
        cell.className = "panel-day";
        cell.dataset.agendaDay = key;
        cell.setAttribute("role", "button");
        cell.setAttribute("tabindex", "0");
        cell.textContent = String(day);

        if (key === today) cell.classList.add("panel-day-today");
        if (lessons.length) cell.classList.add("panel-day-marked");
        if (key === agendaSelectedDay) cell.classList.add("panel-day-selected");

        cell.setAttribute(
            "aria-label",
            `${day} de ${label}${lessons.length ? `, ${lessons.length} aula(s)` : ""}`
        );

        if (lessons.length) {
            const count = document.createElement("em");
            count.className = "panel-day-count";
            count.textContent = String(lessons.length);
            cell.appendChild(count);
        }

        cells.push(cell);
    }

    agendaDays.replaceChildren(...cells);
}

function lessonRow(lesson) {
    const row = document.createElement("div");
    row.className = "panel-lesson";

    const avatar = document.createElement("div");
    avatar.className = "panel-avatar-img panel-fav-avatar";
    avatar.textContent = initials(
        isProfessorAgenda ? lesson.studentName || "?" : lesson.teacherName || "?"
    );
    row.appendChild(avatar);

    const info = document.createElement("div");
    info.className = "panel-lesson-info";

    const title = document.createElement("h4");
    const link = document.createElement("a");
    link.className = "lesson-card-link";
    link.href = `${isProfessorAgenda ? "painel-aulas-professor.html" : "painel-aulas.html"}?aula=${encodeURIComponent(lesson.id)}`;
    link.textContent = isProfessorAgenda
        ? lesson.studentName || "Aluno"
        : lesson.teacherName || "Professor";
    title.appendChild(link);
    info.appendChild(title);

    const meta = document.createElement("span");
    meta.textContent = `${lesson.subjectName ?? ""} · ${formatLessonTime(lesson.startsAt)} · ${formatLessonDuration(lesson.durationMinutes)}`;
    info.appendChild(meta);

    row.appendChild(info);

    const mode = document.createElement("span");
    const inPerson = lesson.teachingMode === "IN_PERSON";
    mode.className = `panel-badge ${inPerson ? "panel-badge-presencial" : "panel-badge-online"}`;
    mode.innerHTML = `<i class='bx ${inPerson ? "bx-map" : "bx-video"}' aria-hidden="true"></i>`;
    mode.appendChild(document.createTextNode(formatLessonMode(lesson.teachingMode)));
    row.appendChild(mode);

    row.appendChild(lessonStatusBadge(lessonDisplayStatus(lesson)));
    return row;
}

function renderDayList(byDate) {
    if (!agendaDayList) return;

    const lessons = byDate.get(agendaSelectedDay) ?? [];
    const [year, month, day] = agendaSelectedDay.split("-").map(Number);
    const title = new Intl.DateTimeFormat("pt-BR", {
        timeZone: "UTC",
        day: "2-digit",
        month: "long",
    }).format(new Date(Date.UTC(year, month - 1, day)));

    const heading = document.createElement("strong");
    heading.className = "agenda-day-title";
    heading.textContent = `${title} · ${lessons.length} aula(s)`;

    if (!lessons.length) {
        const empty = document.createElement("p");
        empty.className = "agenda-day-empty";
        empty.textContent = "Nenhuma aula neste dia.";
        agendaDayList.replaceChildren(heading, empty);
        return;
    }

    agendaDayList.replaceChildren(heading, ...lessons.map(lessonRow));
}

function weekdayIndex(key) {
    const [year, month, day] = key.split("-").map(Number);
    return new Date(Date.UTC(year, month - 1, day)).getUTCDay();
}

function renderBars() {
    if (!panelBars) return;

    const today = agendaTodayKey();
    const todayIndex = (weekdayIndex(today) + 6) % 7;
    const [year, month, day] = today.split("-").map(Number);

    const monday = new Date(Date.UTC(year, month - 1, day - todayIndex));
    const weekKeys = [];

    for (let offset = 0; offset < 7; offset += 1) {
        const date = new Date(monday);
        date.setUTCDate(date.getUTCDate() + offset);

        weekKeys.push(
            `${date.getUTCFullYear()}-${String(date.getUTCMonth() + 1).padStart(2, "0")}-${String(date.getUTCDate()).padStart(2, "0")}`
        );
    }

    const hours = weekKeys.map((key) => {
        const total = agendaLessons
            .filter((lesson) =>
                lesson.status === "CONFIRMED" &&
                lessonLocalDate(new Date(lesson.startsAt)) === key
            )
            .reduce((sum, lesson) => sum + Number(lesson.durationMinutes || 0), 0);

        return total / 60;
    });

    const max = Math.max(1, ...hours);
    const bars = panelBars.querySelectorAll(".panel-bar");

    bars.forEach((bar, index) => {
        const value = hours[index] ?? 0;
        bar.style.height = `${Math.round((value / max) * 100)}%`;
        bar.title = `${value.toFixed(1).replace(".", ",")}h`;
    });
}

function renderAgenda() {
    const byDate = lessonsByDate();

    agendaSelectedDay = defaultSelectedDay(byDate);

    renderLegend(byDate);
    renderCalendar(byDate);
    renderDayList(byDate);
    renderBars();
}

document.addEventListener("click", (event) => {
    if (event.target.closest("[data-agenda-prev]")) {
        shiftMonth(-1);
        return;
    }

    if (event.target.closest("[data-agenda-next]")) {
        shiftMonth(1);
        return;
    }

    if (event.target.closest("[data-agenda-today]")) {
        agendaMonth = currentMonthKey();
        agendaSelectedDay = agendaTodayKey();
        renderAgenda();
        return;
    }

    const day = event.target.closest("[data-agenda-day]");
    if (day) {
        agendaSelectedDay = day.dataset.agendaDay;
        renderAgenda();
    }
});

document.addEventListener("keydown", (event) => {
    if (event.key !== "Enter" && event.key !== " ") return;

    const day = event.target.closest("[data-agenda-day]");
    if (!day) return;

    event.preventDefault();
    agendaSelectedDay = day.dataset.agendaDay;
    renderAgenda();
});

document.addEventListener("DOMContentLoaded", async () => {
    if (!agendaCard && !document.getElementById("panelCalendar")) return;

    agendaMonth = currentMonthKey();
    agendaSelectedDay = agendaTodayKey();
    setAgendaState("loading");

    try {
        agendaLessons = await fetchAgendaLessons();
        setAgendaState("ready");
        renderAgenda();
    } catch (error) {
        if (error instanceof ApiError && error.status === 401) {
            setAgendaState("login");
        } else if (error instanceof ApiError && error.status === 403) {
            setAgendaState("forbidden");
        } else {
            setAgendaState("error");
        }
    }
});