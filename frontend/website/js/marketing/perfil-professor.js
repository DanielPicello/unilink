const detailLoading = document.getElementById("detailLoading");
const detailMissing = document.getElementById("detailMissing");
const detailCard = document.getElementById("detailCard");
const detailSubjectSelect = document.getElementById("detailSubjectSelect");
const detailSubjectDetail = document.getElementById("detailSubjectDetail");
const detailModeSelect = document.getElementById("detailModeSelect");
const detailDate = document.getElementById("detailDate");
const detailTime = document.getElementById("detailTime");
const detailDuration = document.getElementById("detailDuration");
const detailBookingFeedback = document.getElementById("detailBookingFeedback");
const detailBookingSubmit = document.getElementById("detailBookingSubmit");
const detailBookingForm = document.getElementById("detailBookingForm");
const detailBookingGuest = document.getElementById("detailBookingGuest");
const detailBookingSelf = document.getElementById("detailBookingSelf");

const TEACHER_ID_KEY = "unilinkTeacherId";
const SLUG_PAGE_SIZE = 50;

let currentTeacher = null;
let favoriteButton = null;

function formatMoney(value) {
    return `R$ ${Number(value || 0).toFixed(2).replace(".", ",")}`;
}

function setText(id, value) {
    const element = document.getElementById(id);
    if (element) element.textContent = value ?? "";
}

function showMissing(title, text) {
    setText("detailMissingTitle", title);
    setText("detailMissingText", text);
    detailLoading.hidden = true;
    detailCard.hidden = true;
    detailMissing.hidden = false;
}

async function findTeacherBySlug(slug) {
    let page = 0;
    let totalPages = 1;

    while (page < totalPages) {
        const data = await searchTeachers({ page, size: SLUG_PAGE_SIZE });
        totalPages = data?.page?.totalPages ?? 0;

        const found = (data?.content ?? []).find(
            (teacher) => teacherSlug(teacher.fullName, teacher.teacherId) === slug
        );
        if (found) return found;

        page += 1;
    }

    return null;
}

function renderPhoto(teacher) {
    const host = document.getElementById("detailPhoto");
    host.textContent = "";

    if (teacher.photoUrl) {
        const img = document.createElement("img");
        img.src = `http://localhost:8080${teacher.photoUrl}`;
        img.alt = `Foto de ${teacher.fullName}`;
        host.appendChild(img);
        return;
    }

    host.textContent = initials(teacher.fullName);
    host.setAttribute("aria-label", `Foto de ${teacher.fullName}`);
}

function renderModes(teacher) {
    const host = document.getElementById("detailModes");
    host.textContent = "";

    const todos = new Set();
    (teacher.subjects ?? []).forEach((subject) => {
        (subject.teachingModes ?? []).forEach((mode) => todos.add(mode));
    });

    [
        ["ONLINE", "Online", "online"],
        ["IN_PERSON", "Presencial", "presencial"],
    ].forEach(([value, label, className]) => {
        if (!todos.has(value)) return;

        const badge = document.createElement("span");
        badge.className = className;
        badge.textContent = label;
        host.appendChild(badge);
    });
}

function selectedSubject() {
    return (currentTeacher?.subjects ?? []).find(
        (subject) => subject.id === detailSubjectSelect.value
    ) ?? null;
}

function renderSubjectSelect(teacher) {
    detailSubjectSelect.textContent = "";

    (teacher.subjects ?? []).forEach((subject) => {
        const option = document.createElement("option");
        option.value = subject.id;
        option.textContent = subject.subject ?? "";
        detailSubjectSelect.appendChild(option);
    });

    renderSelectedSubject();
    renderModeSelect();
}

function renderSelectedSubject() {
    detailSubjectDetail.textContent = "";

    const subject = selectedSubject();
    if (!subject) return;

    const name = document.createElement("strong");
    name.className = "detalhe-subject-name";
    name.textContent = subject.subject ?? "";
    detailSubjectDetail.appendChild(name);

    const badges = document.createElement("div");
    badges.className = "detalhe-subject-modes";

    (subject.teachingModes ?? []).forEach((mode) => {
        const badge = document.createElement("span");
        badge.className = mode === "IN_PERSON" ? "presencial" : "online";
        badge.textContent = formatLessonMode(mode);
        badges.appendChild(badge);
    });

    detailSubjectDetail.appendChild(badges);
}

function renderModeSelect() {
    detailModeSelect.textContent = "";

    const subject = selectedSubject();
    (subject?.teachingModes ?? []).forEach((mode) => {
        const option = document.createElement("option");
        option.value = mode;
        option.textContent = formatLessonMode(mode);
        detailModeSelect.appendChild(option);
    });
}

function suggestTime() {
    const parts = lessonLocalParts(new Date(Date.now() + 3 * 60 * 60 * 1000));
    const hour = String(Number(parts.hour)).padStart(2, "0");
    const minute = Number(parts.minute) < 30 ? "00" : "30";
    return `${hour}:${minute}`;
}

function renderSelects() {
    const minDate = lessonMinDate();
    detailDate.min = minDate;
    detailDate.value = minDate;

    detailTime.textContent = "";
    lessonTimeOptions().forEach((value) => {
        const option = document.createElement("option");
        option.value = value;
        option.textContent = value;
        detailTime.appendChild(option);
    });
    detailTime.value = suggestTime();

    detailDuration.textContent = "";
    LESSON_DURATION_OPTIONS.forEach((value) => {
        const option = document.createElement("option");
        option.value = String(value);
        option.textContent = formatLessonDuration(value);
        detailDuration.appendChild(option);
    });
    detailDuration.value = "60";
}

function renderCalculation() {
    const duration = Number(detailDuration.value || 60);
    const rate = Number(currentTeacher?.hourlyRate ?? 0);

    setText("detailHourRate", formatMoney(rate));
    setText("detailHoursLabel", formatLessonDuration(duration));
    setText("detailTotal", formatMoney((rate * duration) / 60));
}

function setBookingState(state) {
    [detailBookingForm, detailBookingGuest, detailBookingSelf].forEach((element) => {
        if (element) element.hidden = true;
    });

    if (state === "form" && detailBookingForm) detailBookingForm.hidden = false;
    if (state === "guest" && detailBookingGuest) detailBookingGuest.hidden = false;
    if (state === "self" && detailBookingSelf) detailBookingSelf.hidden = false;
}

function showBookingFeedback(message) {
    detailBookingFeedback.textContent = message ?? "";
    detailBookingFeedback.hidden = !message;
}

async function initBooking(teacher) {
    if (!(teacher.subjects ?? []).length) {
        setText("detailGuestText", "Este professor ainda não possui matérias disponíveis para agendamento.");
        setBookingState("guest");
        return;
    }

    const user = await getOptionalUser().catch(() => null);

    if (user?.id === teacher.teacherId) {
        setBookingState("self");
        return;
    }

    if (!user || !["STUDENT", "STUDENT_TEACHER"].includes(user.role)) {
        setText("detailGuestText", "Faça login como aluno para solicitar aula.");
        setBookingState("guest");
        return;
    }

    setBookingState("form");
}

async function submitBooking() {
    showBookingFeedback("");

    const subject = selectedSubject();
    const mode = detailModeSelect.value;
    const startsAt = localDateTimeToInstant(detailDate.value, detailTime.value);
    const durationMinutes = Number(detailDuration.value);

    if (!subject) {
        showBookingFeedback("Selecione uma matéria.");
        return;
    }

    if (!subject.teachingModes?.includes(mode)) {
        showBookingFeedback("Modalidade indisponível para esta matéria.");
        return;
    }

    const invalid = validateLessonSlot(startsAt, durationMinutes);
    if (invalid) {
        showBookingFeedback(invalid);
        return;
    }

    detailBookingSubmit.disabled = true;
    detailBookingSubmit.textContent = "Enviando...";

    try {
        const created = await requestLesson({
            teacherId: currentTeacher.teacherId,
            teacherSubjectId: subject.id,
            teachingMode: mode,
            startsAt,
            durationMinutes,
        });

        location.href = `painel-aulas.html?nova=${encodeURIComponent(created?.id ?? "")}`;
    } catch (error) {
        showBookingFeedback(apiErrorMessage(error));
        detailBookingSubmit.disabled = false;
        detailBookingSubmit.innerHTML = `<i class='bx bx-calendar-check' aria-hidden="true"></i> Solicitar aula`;
    }
}

detailSubjectSelect.addEventListener("change", () => {
    renderSelectedSubject();
    renderModeSelect();
});

[detailDate, detailTime, detailDuration].forEach((element) => {
    element.addEventListener("change", () => {
        renderCalculation();
        showBookingFeedback("");
    });
});

detailBookingSubmit.addEventListener("click", submitBooking);

async function initFavoriteButton(teacherId) {
    const host = document.getElementById("detailFavoriteHost");
    if (!host) return;

    const status = await loadFavoriteStatus([teacherId]);
    if (status === null) return;

    favoriteButton = createFavoriteButton(
        teacherId,
        status.has(teacherId),
        "detalhe-fav-btn"
    );

    host.replaceChildren(favoriteButton);
}

async function initTeacherDetail() {
    const params = new URLSearchParams(window.location.search);
    const slug = params.get("p");
    const legacyId = params.get("id");
    const storedId = sessionStorage.getItem(TEACHER_ID_KEY);

    if (!slug && !legacyId && !storedId) {
        showMissing(
            "Abra o perfil pela busca",
            "Escolha um professor na página de busca para ver o perfil completo."
        );
        return;
    }

    try {
        let teacherId = legacyId || storedId;

        if (slug) {
            const listed = await findTeacherBySlug(slug);

            if (!listed) {
                showMissing(
                    "Professor não encontrado",
                    "Este perfil pode ter sido desativado ou não estar mais disponível na busca."
                );
                return;
            }

            teacherId = listed.teacherId;
        }

        if (!teacherId) {
            showMissing(
                "Abra o perfil pela busca",
                "Escolha um professor na página de busca para ver o perfil completo."
            );
            return;
        }

        const teacher = await getTeacher(teacherId);
        sessionStorage.setItem(TEACHER_ID_KEY, teacher.teacherId);
        currentTeacher = teacher;

        await initFavoriteButton(teacher.teacherId);

        detailLoading.hidden = true;
        detailCard.hidden = false;

        renderPhoto(teacher);
        setText("detailName", teacher.fullName);
        setText("detailUniversity", teacher.university);
        setText("detailUniversityFact", teacher.university);
        setText("detailCourse", teacher.course);
        setText("detailCourseFact", teacher.course);
        setText("detailPeriod", teacher.period);
        setText("detailCity", teacher.city);
        setText("detailCityFact", teacher.city);
        renderTeacherRating(teacher);
        setText("detailBio", teacher.bio);

        document.title = `${teacher.fullName} | UniLink`;

        renderModes(teacher);
        renderSubjectSelect(teacher);
        renderSelects();
        renderCalculation();
        await initBooking(teacher);
    } catch (error) {
        console.error("Falha ao carregar o professor:", error);

        const semApi = !(error instanceof ApiError);
        showMissing(
            semApi ? "Não foi possível carregar o perfil" : "Professor não encontrado",
            semApi
                ? "Verifique se a API está rodando em localhost:8080 e tente novamente."
                : "Este perfil pode ter sido desativado ou não estar mais disponível na busca."
        );
    }
}

function renderTeacherRating(teacher) {
    const box = document.getElementById("detailRating");
    const text = document.getElementById("detailRatingText");
    if (!box || !text) return;

    const nota = ratingText(teacher.averageRating);
    const total = Number(teacher.totalRatings ?? 0);
    const semAvaliacao = !nota || total <= 0;

    text.textContent = semAvaliacao
        ? "Sem avaliações"
        : `${nota} (${total})`;
    box.classList.toggle("detalhe-rating-empty", semAvaliacao);
}

function renderDemoChip() {
    if (typeof DEMO_ENABLED === "undefined" || !DEMO_ENABLED) return;

    const host = document.querySelector(".nav-buttons");
    if (!host || document.getElementById("demoModeChip")) return;

    const chip = document.createElement("span");
    chip.id = "demoModeChip";
    chip.className = "demo-chip";
    chip.title = "Modo demo: conclusão liberada antes do término; demais regras mantidas.";
    chip.innerHTML = "<i class='bx bx-bulb' aria-hidden='true'></i> Modo demo";
    host.prepend(chip);
}

renderDemoChip();
initTeacherDetail();