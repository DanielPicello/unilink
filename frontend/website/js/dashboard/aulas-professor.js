const LESSON_FILTERS = [
    { key: "", label: "Todas" },
    { key: "PENDING", label: "Pendentes" },
    { key: "CONFIRMED", label: "Confirmadas" },
    { key: "DONE", label: "Concluídas" },
    { key: "CLOSED", label: "Encerradas" },
];

const lessonsList = document.getElementById("lessonsList");
const proximasAulas = document.getElementById("proximasAulas");
const lessonsFilters = document.getElementById("lessonFilters");
const lessonsSearch = document.getElementById("lessonsSearch");
const lessonsMode = document.getElementById("lessonsMode");
const lessonsPeriod = document.getElementById("lessonsPeriod");
const lessonsPager = document.getElementById("lessonsPager");
const lessonsStats = document.getElementById("lessonsStats");
const lessonsLoading = document.getElementById("lessonsLoading");
const lessonsEmpty = document.getElementById("lessonsEmpty");
const lessonsError = document.getElementById("lessonsError");
const lessonsForbidden = document.getElementById("lessonsForbidden");
const lessonsLogin = document.getElementById("lessonsLogin");
const lessonsRetry = document.getElementById("lessonsRetry");
const lessonsFeedback = document.getElementById("lessonsActionFeedback");

let lessonsAll = [];
let lessonsFilter = "";
let lessonsSearchTerm = "";
let lessonsModeFilter = "";
let lessonsPeriodFilter = "";
let lessonsPage = 1;

function setLessonsState(state) {
    [lessonsLoading, lessonsEmpty, lessonsError, lessonsForbidden, lessonsLogin].forEach((element) => {
        if (element) element.hidden = true;
    });

    if (!lessonsList) return;

    if (state === "ready") {
        lessonsList.hidden = false;
        return;
    }

    lessonsList.hidden = true;

    const target = {
        loading: lessonsLoading,
        empty: lessonsEmpty,
        error: lessonsError,
        forbidden: lessonsForbidden,
        login: lessonsLogin,
    }[state];

    if (target) target.hidden = false;
}

function lessonsStatuses(filter) {
    if (filter === "PENDING") return ["PENDING"];
    if (filter === "CONFIRMED") return ["CONFIRMED"];
    if (filter === "DONE") return ["COMPLETION_PENDING", "COMPLETED"];
    if (filter === "CLOSED") return ["REJECTED", "CANCELLED", "EXPIRED", "DISPUTED"];
    return null;
}

function lessonCanRespond(lesson) {
    if (lesson.status !== "PENDING") return false;
    return !lessonResponseExpired(lesson);
}

function lessonCanCancel(lesson) {
    if (!["PENDING", "CONFIRMED"].includes(lesson.status)) return false;

    const starts = lesson?.startsAt ? new Date(lesson.startsAt).getTime() : Infinity;
    if (Date.now() >= starts) return false;

    if (lesson.status === "PENDING" && lessonResponseExpired(lesson)) return false;

    return true;
}

function actionButton(label, attribute, lessonId, className = "") {
    const button = document.createElement("button");
    button.type = "button";
    button.className = `panel-btn-outline panel-btn-sm ${className}`.trim();
    button.textContent = label;
    button.setAttribute(attribute, lessonId);
    return button;
}

function lessonMatches(lesson) {
    const statuses = lessonsStatuses(lessonsFilter);
    if (statuses && !statuses.includes(lesson.status)) return false;

    if (lessonsModeFilter && lesson.teachingMode !== lessonsModeFilter) return false;

    const starts = lesson?.startsAt ? new Date(lesson.startsAt).getTime() : 0;
    if (lessonsPeriodFilter === "future" && starts <= Date.now()) return false;
    if (lessonsPeriodFilter === "past" && starts >= Date.now()) return false;

    if (lessonsSearchTerm) {
        const text = `${lesson.studentName ?? ""} ${lesson.subjectName ?? ""}`.toLowerCase();
        if (!text.includes(lessonsSearchTerm)) return false;
    }

    return true;
}

function renderLessonCard(lesson) {
    const card = document.createElement("div");
    card.className = "panel-lesson";

    const avatar = document.createElement("div");
    avatar.className = "panel-avatar-img panel-fav-avatar";
    avatar.textContent = initials(lesson.studentName || "?");
    card.appendChild(avatar);

    const info = document.createElement("div");
    info.className = "panel-lesson-info";

    const title = document.createElement("h4");
    const link = document.createElement("a");
    link.className = "lesson-card-link";
    link.href = `painel-aulas-professor.html?aula=${encodeURIComponent(lesson.id)}`;
    link.textContent = lesson.studentName || "Aluno";
    title.appendChild(link);
    info.appendChild(title);

    const meta = document.createElement("span");
    meta.textContent = `${lesson.subjectName ?? ""} · ${formatLessonDateTime(lesson.startsAt)} · ${formatLessonDuration(lesson.durationMinutes)}`;
    info.appendChild(meta);

    if (lesson.status === "PENDING" && lesson.expiresAt) {
        const note = document.createElement("span");
        note.className = "lesson-note";
        note.textContent = `Você tem até ${formatLessonDateTime(lesson.expiresAt)} para responder`;
        info.appendChild(note);
    }

    card.appendChild(info);

    const mode = document.createElement("span");
    const inPerson = lesson.teachingMode === "IN_PERSON";
    mode.className = `panel-badge ${inPerson ? "panel-badge-presencial" : "panel-badge-online"}`;
    mode.innerHTML = `<i class='bx ${inPerson ? "bx-map" : "bx-video"}' aria-hidden="true"></i>`;
    mode.appendChild(document.createTextNode(formatLessonMode(lesson.teachingMode)));
    card.appendChild(mode);

    const price = document.createElement("span");
    price.className = "panel-lesson-price";
    price.textContent = formatLessonMoney(lesson.totalPrice);
    card.appendChild(price);

    card.appendChild(lessonStatusBadge(lessonDisplayStatus(lesson)));

    const actions = document.createElement("div");
    actions.className = "lesson-actions";

    actions.appendChild(actionButton("Ver detalhes", "data-detail-lesson", lesson.id));

    if (lessonCanRespond(lesson)) {
        actions.appendChild(actionButton("Confirmar", "data-confirm-lesson", lesson.id));
        actions.appendChild(actionButton("Recusar", "data-reject-lesson", lesson.id));
    } else if (lessonCanCancel(lesson)) {
        actions.appendChild(actionButton("Cancelar", "data-cancel-lesson", lesson.id));
    }

    card.appendChild(actions);
    return card;
}

function renderSummaryRow(lesson) {
    const row = document.createElement("div");
    row.className = "panel-lesson";

    const avatar = document.createElement("div");
    avatar.className = "panel-avatar-img panel-fav-avatar";
    avatar.textContent = initials(lesson.studentName || "?");
    row.appendChild(avatar);

    const info = document.createElement("div");
    info.className = "panel-lesson-info";

    const title = document.createElement("h4");
    const link = document.createElement("a");
    link.className = "lesson-card-link";
    link.href = `painel-aulas-professor.html?aula=${encodeURIComponent(lesson.id)}`;
    link.textContent = lesson.studentName || "Aluno";
    title.appendChild(link);
    info.appendChild(title);

    const meta = document.createElement("span");
    meta.textContent = `${lesson.subjectName ?? ""} · ${formatLessonDateTime(lesson.startsAt)}`;
    info.appendChild(meta);

    row.appendChild(info);

    const price = document.createElement("span");
    price.className = "panel-lesson-price";
    price.textContent = formatLessonMoney(lesson.totalPrice);
    row.appendChild(price);

    return row;
}

function renderFilters() {
    if (!lessonsFilters) return;

    lessonsFilters.replaceChildren(
        ...LESSON_FILTERS.map(({ key, label }) => {
            const button = document.createElement("button");
            button.type = "button";
            button.className = `lesson-filter-btn${key === lessonsFilter ? " active" : ""}`;
            button.textContent = label;
            button.dataset.filter = key;
            return button;
        })
    );
}

function showLessonsFeedback(message) {
    if (!lessonsFeedback) return;
    lessonsFeedback.textContent = message ?? "";
    lessonsFeedback.hidden = !message;
}

function renderLessonsStats(visible) {
    renderListStats(lessonsStats, [
        { icon: "bx-book-open", color: "blue", label: "Total de aulas", value: visible.length },
        { icon: "bx-time-five", color: "orange", label: "Pendentes", value: visible.filter((item) => item.status === "PENDING").length },
        { icon: "bx-check-circle", color: "green", label: "Confirmadas", value: visible.filter((item) => item.status === "CONFIRMED").length },
    ]);
}

function renderLessons() {
    if (!lessonsList) return;

    const visible = lessonsAll
        .filter(lessonMatches)
        .sort((a, b) => new Date(b.startsAt) - new Date(a.startsAt));

    renderLessonsStats(visible);

    if (!visible.length) {
        renderListPager(lessonsPager, listPagerModel(0, 1), () => { });
        setLessonsState("empty");
        return;
    }

    const model = listPagerModel(visible.length, lessonsPage);
    const pageItems = visible.slice(
        (model.page - 1) * model.size,
        model.page * model.size
    );

    lessonsList.replaceChildren(...pageItems.map(renderLessonCard));

    renderListPager(lessonsPager, model, (page) => {
        lessonsPage = page;
        renderLessons();
    });

    setLessonsState("ready");
}

async function loadLessons() {
    if (!lessonsList) return;

    setLessonsState("loading");

    try {
        lessonsAll = await fetchAllLessons("teacher");
        lessonsPage = 1;
        renderFilters();
        renderLessons();
    } catch (error) {
        if (error instanceof ApiError && error.status === 401) {
            setLessonsState("login");
        } else if (error instanceof ApiError && error.status === 403) {
            setLessonsState("forbidden");
        } else {
            setLessonsState("error");
        }
    }
}

document.addEventListener("lessons:refresh", () => loadLessons());

async function loadProximasAulas() {
    if (!proximasAulas) return;

    try {
        const lessons = await fetchAllLessons("teacher");
        const now = Date.now();

        const upcoming = lessons
            .filter((lesson) =>
                lesson.status === "CONFIRMED" &&
                new Date(lesson.startsAt).getTime() > now
            )
            .sort((a, b) => new Date(a.startsAt) - new Date(b.startsAt))
            .slice(0, 3);

        if (!upcoming.length) {
            const empty = document.createElement("p");
            empty.className = "panel-fav-empty";
            empty.textContent = "Nenhuma aula confirmada nos próximos dias.";
            proximasAulas.replaceChildren(empty);
            return;
        }

        proximasAulas.replaceChildren(...upcoming.map(renderSummaryRow));
    } catch (error) {
        const empty = document.createElement("p");
        empty.className = "panel-fav-empty";
        empty.textContent = "Não foi possível carregar as próximas aulas.";
        proximasAulas.replaceChildren(empty);
    }
}

if (lessonsFilters) {
    lessonsFilters.addEventListener("click", (event) => {
        const button = event.target.closest("[data-filter]");
        if (!button) return;

        lessonsFilter = button.dataset.filter;
        lessonsPage = 1;
        showLessonsFeedback("");
        renderFilters();
        renderLessons();
    });
}

if (lessonsSearch) {
    lessonsSearch.addEventListener("input", () => {
        lessonsSearchTerm = lessonsSearch.value.trim().toLowerCase();
        lessonsPage = 1;
        renderLessons();
    });
}

if (lessonsMode) {
    lessonsMode.addEventListener("change", () => {
        lessonsModeFilter = lessonsMode.value;
        lessonsPage = 1;
        renderLessons();
    });
}

if (lessonsPeriod) {
    lessonsPeriod.addEventListener("change", () => {
        lessonsPeriodFilter = lessonsPeriod.value;
        lessonsPage = 1;
        renderLessons();
    });
}

if (lessonsRetry) {
    lessonsRetry.addEventListener("click", () => loadLessons());
}

document.addEventListener("click", async (event) => {
    const confirmButton = event.target.closest("[data-confirm-lesson]");
    const rejectButton = event.target.closest("[data-reject-lesson]");
    const cancelButton = event.target.closest("[data-cancel-lesson]");

    const button = confirmButton || rejectButton || cancelButton;
    if (!button) return;

    button.disabled = true;

    try {
        if (confirmButton) await confirmLesson(confirmButton.dataset.confirmLesson);
        if (rejectButton) await rejectLesson(rejectButton.dataset.rejectLesson);
        if (cancelButton) await cancelLesson(cancelButton.dataset.cancelLesson);

        showLessonsFeedback("");
        await loadLessons();
    } catch (error) {
        showLessonsFeedback(apiErrorMessage(error));
        button.disabled = false;
    }
});

document.addEventListener("DOMContentLoaded", () => {
    if (proximasAulas) {
        loadProximasAulas();
        return;
    }

    if (!lessonsList) return;

    loadLessons();
});