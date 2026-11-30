const ALUNOS_FILTERS = [
    { key: "", label: "Todos" },
    { key: "ativos", label: "Com aula futura" },
    { key: "concluidos", label: "Com aula concluída" },
];

const alunosList = document.getElementById("alunosList");
const alunosSearch = document.getElementById("alunosSearch");
const alunosFilters = document.getElementById("alunosFilters");
const alunosPager = document.getElementById("alunosPager");
const alunosStats = document.getElementById("alunosStats");
const alunosLoading = document.getElementById("alunosLoading");
const alunosEmpty = document.getElementById("alunosEmpty");
const alunosError = document.getElementById("alunosError");
const alunosForbidden = document.getElementById("alunosForbidden");
const alunosLogin = document.getElementById("alunosLogin");
const alunosRetry = document.getElementById("alunosRetry");
const alunosStat = document.getElementById("alunosStat");
const alunosDelta = document.getElementById("alunosDelta");
const alunosDetalheHost = document.getElementById("alunoDetalheHost");

let alunosData = [];
let alunosFilter = "";
let alunosSearchTerm = "";
let alunosPage = 1;
const ALUNOS_PAGE_SIZE = 6;

function setAlunosState(state) {
    [alunosLoading, alunosEmpty, alunosError, alunosForbidden, alunosLogin].forEach((element) => {
        if (element) element.hidden = true;
    });

    if (!alunosList) return;

    if (state === "ready") {
        alunosList.hidden = false;
        return;
    }

    alunosList.hidden = true;

    const target = {
        loading: alunosLoading,
        empty: alunosEmpty,
        error: alunosError,
        forbidden: alunosForbidden,
        login: alunosLogin,
    }[state];

    if (target) target.hidden = false;
}

function buildAlunos(lessons) {
    const map = new Map();
    const now = Date.now();

    lessons.forEach((lesson) => {
        if (!lesson.studentId) return;

        if (!map.has(lesson.studentId)) {
            map.set(lesson.studentId, {
                id: lesson.studentId,
                name: lesson.studentName || "Aluno",
                lessons: [],
                subjects: new Set(),
            });
        }

        const aluno = map.get(lesson.studentId);
        aluno.lessons.push(lesson);

        if (lesson.subjectName) aluno.subjects.add(lesson.subjectName);
    });

    return [...map.values()]
        .map((aluno) => {
            aluno.lessons.sort((a, b) => new Date(b.startsAt) - new Date(a.startsAt));

            aluno.upcoming = aluno.lessons.filter(
                (lesson) =>
                    lesson.status === "CONFIRMED" &&
                    new Date(lesson.startsAt).getTime() > now
            ).length;

            aluno.completed = aluno.lessons.filter(
                (lesson) => lesson.status === "COMPLETED"
            ).length;

            aluno.hoursMinutes = aluno.lessons
                .filter((lesson) => lesson.status === "COMPLETED")
                .reduce((sum, lesson) => sum + Number(lesson.durationMinutes || 0), 0);

            aluno.lastStartsAt = aluno.lessons[0]?.startsAt ?? null;
            return aluno;
        })
        .sort((a, b) => new Date(b.lastStartsAt ?? 0) - new Date(a.lastStartsAt ?? 0));
}

function alunosVisiveis() {
    return alunosData.filter((aluno) => {
        if (alunosFilter === "ativos" && !aluno.upcoming) return false;
        if (alunosFilter === "concluidos" && !aluno.completed) return false;

        if (!alunosSearchTerm) return true;

        const text = `${aluno.name} ${[...aluno.subjects].join(" ")}`.toLowerCase();
        return text.includes(alunosSearchTerm);
    });
}

function renderAlunosFilters() {
    if (!alunosFilters) return;

    alunosFilters.replaceChildren(
        ...ALUNOS_FILTERS.map(({ key, label }) => {
            const button = document.createElement("button");
            button.type = "button";
            button.className = `lesson-filter-btn${key === alunosFilter ? " active" : ""}`;
            button.textContent = label;
            button.dataset.alunoFilter = key;
            return button;
        })
    );
}

function renderAlunosStats(visible) {
    renderListStats(alunosStats, [
        { icon: "bx-group", color: "blue", label: "Total de alunos", value: visible.length },
        { icon: "bx-calendar-check", color: "orange", label: "Com aula futura", value: visible.filter((item) => item.upcoming > 0).length },
        { icon: "bx-check-circle", color: "green", label: "Com aula concluída", value: visible.filter((item) => item.completed > 0).length },
    ]);
}

function renderAlunoCard(aluno) {
    const card = document.createElement("div");
    card.className = "student-card";

    const avatar = document.createElement("div");
    avatar.className = "panel-avatar-img panel-fav-avatar";
    avatar.textContent = initials(aluno.name);
    card.appendChild(avatar);

    const info = document.createElement("div");
    info.className = "student-card-info";

    const title = document.createElement("h4");
    title.textContent = aluno.name;
    info.appendChild(title);

    const meta = document.createElement("span");
    meta.textContent = aluno.lastStartsAt
        ? `Última aula em ${formatLessonDate(aluno.lastStartsAt)}`
        : "Sem aulas registradas";
    info.appendChild(meta);

    const tags = document.createElement("div");
    tags.className = "student-card-tags";

    [...aluno.subjects].slice(0, 4).forEach((subject) => {
        const tag = document.createElement("span");
        tag.className = "student-tag";
        tag.textContent = subject;
        tags.appendChild(tag);
    });

    if (tags.childElementCount) info.appendChild(tags);
    card.appendChild(info);

    const stats = document.createElement("div");
    stats.className = "student-card-stats";

    [
        [String(aluno.lessons.length), "aulas"],
        [String(aluno.completed), "concluídas"],
        [formatLessonDuration(aluno.hoursMinutes) || "0min", "em horas"],
    ].forEach(([value, label]) => {
        const item = document.createElement("span");
        const strong = document.createElement("strong");
        strong.textContent = value;
        item.append(strong, document.createTextNode(label));
        stats.appendChild(item);
    });

    card.appendChild(stats);

    const button = document.createElement("button");
    button.type = "button";
    button.className = "panel-btn-outline panel-btn-sm";
    button.textContent = "Ver aulas";
    button.dataset.alunoId = aluno.id;
    card.appendChild(button);

    return card;
}

function renderAlunos() {
    if (!alunosList) return;

    const visible = alunosVisiveis();
    renderAlunosStats(visible);

    if (!visible.length) {
        renderListPager(alunosPager, listPagerModel(0, 1, ALUNOS_PAGE_SIZE), () => { });
        setAlunosState("empty");
        return;
    }

    const model = listPagerModel(visible.length, alunosPage, ALUNOS_PAGE_SIZE);
    const pageItems = visible.slice(
        (model.page - 1) * model.size,
        model.page * model.size
    );

    alunosList.replaceChildren(...pageItems.map(renderAlunoCard));

    renderListPager(alunosPager, model, (page) => {
        alunosPage = page;
        renderAlunos();
    });

    setAlunosState("ready");
}

function ensureAlunoDetail() {
    let panel = document.getElementById("alunoDetalhePanel");

    if (!panel) {
        panel = document.createElement("section");
        panel.className = "panel-card lesson-detail";
        panel.id = "alunoDetalhePanel";
        panel.setAttribute("role", "region");
        panel.setAttribute("aria-label", "Detalhes do aluno");
        panel.hidden = true;

        (alunosDetalheHost ?? document.querySelector(".panel-content")).appendChild(panel);
    }

    return panel;
}

function closeAlunoDetail() {
    const panel = document.getElementById("alunoDetalhePanel");
    if (panel) panel.hidden = true;
}

function alunoLessonRow(lesson, aluno) {
    const row = document.createElement("div");
    row.className = "panel-lesson";

    const avatar = document.createElement("div");
    avatar.className = "panel-avatar-img panel-fav-avatar";
    avatar.textContent = initials(aluno.name);
    row.appendChild(avatar);

    const info = document.createElement("div");
    info.className = "panel-lesson-info";

    const title = document.createElement("h4");
    const link = document.createElement("a");
    link.className = "lesson-card-link";
    link.href = `painel-aulas-professor.html?aula=${encodeURIComponent(lesson.id)}`;
    link.textContent = lesson.subjectName || "Aula";
    title.appendChild(link);
    info.appendChild(title);

    const meta = document.createElement("span");
    meta.textContent = `${formatLessonDateTime(lesson.startsAt)} · ${formatLessonDuration(lesson.durationMinutes)}`;
    info.appendChild(meta);

    row.appendChild(info);
    row.appendChild(lessonStatusBadge(lessonDisplayStatus(lesson)));

    return row;
}

function renderAlunoDetail(aluno) {
    const panel = ensureAlunoDetail();

    panel.replaceChildren();
    panel.hidden = false;

    const head = document.createElement("div");
    head.className = "lesson-detail-head";

    const title = document.createElement("div");
    const heading = document.createElement("h2");
    heading.textContent = aluno.name;

    const subtitle = document.createElement("span");
    subtitle.className = "lesson-muted";
    subtitle.textContent = "Histórico de aulas com você";

    title.append(heading, subtitle);

    const close = document.createElement("button");
    close.type = "button";
    close.className = "lesson-detail-close";
    close.textContent = "×";
    close.setAttribute("aria-label", "Fechar detalhes do aluno");
    close.dataset.alunoClose = "1";

    head.append(title, close);
    panel.appendChild(head);

    const grid = document.createElement("div");
    grid.className = "lesson-detail-grid";

    [
        ["Aulas solicitadas", String(aluno.lessons.length)],
        ["Aulas concluídas", String(aluno.completed)],
        ["Horas concluídas", formatLessonDuration(aluno.hoursMinutes) || "0min"],
        ["Matérias", [...aluno.subjects].join(", ") || "—"],
        ["Próximas confirmadas", String(aluno.upcoming)],
        ["Última aula", aluno.lastStartsAt ? formatLessonDateTime(aluno.lastStartsAt) : "—"],
    ].forEach(([label, value]) => {
        const row = document.createElement("div");
        row.className = "lesson-detail-row";

        const span = document.createElement("span");
        span.textContent = label;

        const strong = document.createElement("strong");
        strong.textContent = value || "—";

        row.append(span, strong);
        grid.appendChild(row);
    });

    panel.appendChild(grid);

    const section = document.createElement("div");
    section.className = "lesson-reschedule-section";

    const sectionTitle = document.createElement("h3");
    sectionTitle.textContent = "Aulas";
    section.appendChild(sectionTitle);

    const list = document.createElement("div");
    list.className = "panel-lesson-list";
    aluno.lessons.forEach((lesson) => list.appendChild(alunoLessonRow(lesson, aluno)));
    section.appendChild(list);

    panel.appendChild(section);
    panel.scrollIntoView({ behavior: "smooth", block: "start" });
}

async function loadAlunos() {
    if (!alunosList) return;

    setAlunosState("loading");

    try {
        alunosData = buildAlunos(await fetchAllLessons("teacher"));
        alunosPage = 1;
        renderAlunosFilters();
        renderAlunos();
    } catch (error) {
        if (error instanceof ApiError && error.status === 401) {
            setAlunosState("login");
        } else if (error instanceof ApiError && error.status === 403) {
            setAlunosState("forbidden");
        } else {
            setAlunosState("error");
        }
    }
}

async function updateAlunosStat() {
    if (!alunosStat) return;

    try {
        const data = buildAlunos(await fetchAllLessons("teacher"));

        alunosStat.textContent = String(
            data.filter((aluno) => aluno.upcoming > 0).length
        );

        if (alunosDelta) {
            alunosDelta.textContent = `${data.length} aluno(s) com aulas registradas`;
        }
    } catch (error) {
        alunosStat.textContent = "—";
        if (alunosDelta) alunosDelta.textContent = "Indisponível";
    }
}

if (alunosFilters) {
    alunosFilters.addEventListener("click", (event) => {
        const button = event.target.closest("[data-aluno-filter]");
        if (!button) return;

        alunosFilter = button.dataset.alunoFilter;
        alunosPage = 1;
        renderAlunosFilters();
        renderAlunos();
    });
}

if (alunosSearch) {
    alunosSearch.addEventListener("input", () => {
        alunosSearchTerm = alunosSearch.value.trim().toLowerCase();
        alunosPage = 1;
        renderAlunos();
    });
}

if (alunosRetry) {
    alunosRetry.addEventListener("click", () => loadAlunos());
}

document.addEventListener("click", (event) => {
    if (event.target.closest("[data-aluno-close]")) {
        closeAlunoDetail();
        return;
    }

    const button = event.target.closest("[data-aluno-id]");
    if (!button) return;

    const aluno = alunosData.find((item) => item.id === button.dataset.alunoId);
    if (aluno) renderAlunoDetail(aluno);
});

document.addEventListener("DOMContentLoaded", () => {
    if (alunosList) {
        loadAlunos();
        return;
    }

    if (alunosStat) updateAlunosStat();
});