const LESSON_EVENT_LABELS = Object.freeze({
    LESSON_REQUESTED: "Aula solicitada",
    LESSON_CONFIRMED: "Aula confirmada",
    LESSON_REJECTED: "Aula recusada",
    LESSON_CANCELLED: "Aula cancelada",
    LESSON_EXPIRED: "Aula expirada",
    RESCHEDULE_REQUESTED: "Remarcação solicitada",
    RESCHEDULE_ACCEPTED: "Remarcação aceita",
    RESCHEDULE_REJECTED: "Remarcação recusada",
    RESCHEDULE_CANCELLED: "Remarcação cancelada",
    RESCHEDULE_EXPIRED: "Remarcação expirada",
    COMPLETION_REQUESTED: "Conclusão solicitada",
    LESSON_COMPLETED: "Aula concluída",
    LESSON_DISPUTED: "Aula em disputa",
});

const RESCHEDULE_STATUS_LABELS = Object.freeze({
    PENDING: "Pendente",
    ACCEPTED: "Aceita",
    REJECTED: "Recusada",
    CANCELLED: "Cancelada",
    EXPIRED: "Expirada",
});

const EVENT_DATA_LABELS = Object.freeze({
    rescheduleRequestId: "Proposta",
    previousStartsAt: "Horário anterior",
    proposedStartsAt: "Novo horário",
    proposedDurationMinutes: "Nova duração",
    previousEndsAt: "Término anterior",
    previousDurationMinutes: "Duração anterior",
    newStartsAt: "Novo início",
    newEndsAt: "Novo término",
    newDurationMinutes: "Nova duração",
});

const detailHost = document.getElementById("lessonDetailHost");

let detailUser = null;
let detailLessonId = null;
let detailLesson = null;
let detailRating = null;
let detailEvents = [];
let detailEventPage = 0;
let detailEventsTotalPages = 0;
let detailReschedules = [];
let detailBusy = false;
let ratingChoice = null;
let ratingBusy = false;

function detailElement(tag, className = "", text = "") {
    const element = document.createElement(tag);
    if (className) element.className = className;
    if (text !== "") element.textContent = text;
    return element;
}

function detailRow(label, value) {
    const row = detailElement("div", "lesson-detail-row");
    row.appendChild(detailElement("span", "", label));
    row.appendChild(detailElement("strong", "", value || "—"));
    return row;
}

function ensureDetailModal() {
    let modal = document.getElementById("lessonDetailModal");

    if (!modal) {
        modal = detailElement("div", "lesson-modal-backdrop");
        modal.id = "lessonDetailModal";
        modal.hidden = true;
        modal.dataset.modalBackdrop = "1";

        const dialog = detailElement("div", "lesson-modal");
        dialog.setAttribute("role", "dialog");
        dialog.setAttribute("aria-modal", "true");
        dialog.setAttribute("aria-label", "Detalhes da aula");

        const head = detailElement("div", "lesson-modal-head");
        const body = detailElement("div", "lesson-modal-body");

        dialog.append(head, body);
        modal.appendChild(dialog);

        (detailHost ?? document.body).appendChild(modal);
    }

    return modal;
}

function detailHead(title, subtitle) {
    const head = detailElement("div");

    const copy = detailElement("div");
    copy.appendChild(detailElement("h2", "", title));
    if (subtitle) copy.appendChild(detailElement("span", "lesson-muted", subtitle));

    const close = detailElement("button", "lesson-detail-close", "×");
    close.type = "button";
    close.setAttribute("aria-label", "Fechar detalhes");
    close.dataset.detailClose = "1";

    head.append(copy, close);
    return head;
}

function closeDetail() {
    const modal = document.getElementById("lessonDetailModal");
    if (!modal) return;

    closeRatingModal();
    modal.hidden = true;
    document.body.classList.remove("lesson-modal-open");

    detailLessonId = null;
    detailLesson = null;

    const url = new URL(window.location.href);
    url.searchParams.delete("aula");
    window.history.replaceState(null, "", url);
}

function detailLoading(modal) {
    const head = modal.querySelector(".lesson-modal-head");
    const body = modal.querySelector(".lesson-modal-body");

    head.replaceChildren(detailHead("Detalhes da aula", "Carregando..."));
    head.querySelector("[data-detail-close]")?.focus();

    const state = detailElement("div", "fav-state");
    state.appendChild(detailElement("i", "bx bx-loader-alt bx-spin"));
    state.appendChild(detailElement("strong", "", "Carregando detalhes..."));

    body.replaceChildren(state);
}

function detailError(modal, error) {
    const head = modal.querySelector(".lesson-modal-head");
    const body = modal.querySelector(".lesson-modal-body");

    head.replaceChildren(detailHead("Detalhes da aula"));
    head.querySelector("[data-detail-close]")?.focus();

    const state = detailElement("div", "fav-state");
    state.appendChild(detailElement("i", "bx bx-error-circle"));
    state.appendChild(detailElement("strong", "", "Não foi possível carregar os detalhes"));
    state.appendChild(detailElement("span", "", apiErrorMessage(error)));

    body.replaceChildren(state);
}

function detailAction(label, action, value, className = "") {
    const button = detailElement(
        "button",
        `panel-btn-outline panel-btn-sm ${className}`.trim(),
        label
    );
    button.type = "button";
    button.dataset.detailAction = action;
    if (value) button.dataset.detailValue = value;
    return button;
}

function detailNote(text) {
    return detailElement("p", "lesson-muted", text);
}

function suggestDetailTime() {
    const parts = lessonLocalParts(new Date(Date.now() + 3 * 60 * 60 * 1000));
    const hour = String(Number(parts.hour)).padStart(2, "0");
    const minute = Number(parts.minute) < 30 ? "00" : "30";
    return `${hour}:${minute}`;
}

function validateRescheduleSlot(lesson, startsAt, durationMinutes) {
    const invalid = validateLessonSlot(startsAt, durationMinutes);

    if (invalid) {
        if (invalid.startsWith("A duração")) {
            return "A duração deve ser entre 60 e 240 minutos, em intervalos de 30.";
        }
        if (invalid.includes("2 horas")) {
            return "O novo horário deve ter pelo menos 2 horas de antecedência.";
        }
        if (invalid.includes("60 dias")) {
            return "O novo horário não pode ultrapassar 60 dias.";
        }
        if (invalid.includes("30 minutos")) {
            return "O horário deve começar em intervalos de 30 minutos.";
        }
        return invalid;
    }

    const sameStart =
        new Date(startsAt).getTime() === new Date(lesson.startsAt).getTime();
    const sameDuration = Number(durationMinutes) === Number(lesson.durationMinutes);

    if (sameStart && sameDuration) {
        return "O novo agendamento deve ser diferente do atual.";
    }

    return "";
}

function buildRescheduleForm(lesson) {
    const form = detailElement("form", "lesson-reschedule-form");
    const grid = detailElement("div", "lesson-reschedule-grid");

    const dateLabel = detailElement("label", "", "Nova data");
    const date = detailElement("input");
    date.type = "date";
    date.name = "date";
    date.min = lessonMinDate();
    date.value = lessonMinDate();
    dateLabel.appendChild(date);

    const timeLabel = detailElement("label", "", "Novo horário");
    const time = detailElement("select");
    time.name = "time";
    lessonTimeOptions().forEach((value) => {
        const option = detailElement("option", "", value);
        option.value = value;
        time.appendChild(option);
    });
    time.value = suggestDetailTime();
    timeLabel.appendChild(time);

    const durationLabel = detailElement("label", "", "Nova duração");
    const duration = detailElement("select");
    duration.name = "duration";
    LESSON_DURATION_OPTIONS.forEach((value) => {
        const option = detailElement("option", "", formatLessonDuration(value));
        option.value = String(value);
        duration.appendChild(option);
    });
    duration.value = String(lesson.durationMinutes);
    durationLabel.appendChild(duration);

    grid.append(dateLabel, timeLabel, durationLabel);

    const feedback = detailElement("p", "lesson-inline-feedback");
    feedback.hidden = true;

    const submit = detailElement("button", "panel-btn-outline", "Propor novo horário");
    submit.type = "submit";

    form.append(grid, feedback, submit);
    return form;
}

function renderDetailActions(container) {
    const lesson = detailLesson;
    const box = detailElement("div", "lesson-detail-actions");
    const status = lesson.status;
    const starts = new Date(lesson.startsAt).getTime();
    const ends = new Date(lesson.endsAt).getTime();
    const now = Date.now();
    const isStudent = detailUser?.id === lesson.studentId;

    if (status === "PENDING") {
        if (!lessonResponseExpired(lesson)) {
            if (isStudent) {
                box.appendChild(detailAction("Cancelar solicitação", "cancel", lesson.id));
            } else {
                box.appendChild(detailAction("Confirmar", "confirm", lesson.id));
                box.appendChild(detailAction("Recusar", "reject", lesson.id));
            }
        } else {
            box.appendChild(detailNote("O prazo para responder esta solicitação terminou."));
        }
    } else if (status === "CONFIRMED") {
        if (now < starts) {
            box.appendChild(detailAction("Cancelar aula", "cancel", lesson.id));
        }

        if (DEMO_ENABLED || now >= ends) {
            box.appendChild(detailAction("Pedir conclusão", "completion-request", lesson.id));

            if (DEMO_ENABLED && now < ends) {
                box.appendChild(detailNote("Modo demo: conclusão liberada antes do término."));
            }
        } else if (now >= starts) {
            box.appendChild(detailNote("Aula em andamento. A conclusão fica disponível após o término."));
        }
    } else if (status === "COMPLETION_PENDING") {
        const requestedByMe = lesson.completionRequestedBy === detailUser?.id;

        if (requestedByMe) {
            box.appendChild(detailNote("Aguardando a outra parte confirmar a conclusão."));
        } else {
            box.appendChild(detailAction("Confirmar conclusão", "completion-confirm", lesson.id));
            box.appendChild(detailAction("Contestar conclusão", "completion-dispute", lesson.id, "panel-btn-danger"));
        }
    } else if (status === "COMPLETED") {
        if (isStudent) {
            if (detailRating) {
                const nota = ratingText(detailRating.rating) ?? "—";
                box.appendChild(detailNote(`Você avaliou: ${nota}/5.`));
            } else {
                box.appendChild(
                    detailAction("Avaliar professor", "rating-open", lesson.id)
                );
            }
        } else {
            box.appendChild(
                detailNote("Aula concluída — sem ações disponíveis.")
            );
        }
    } else {
        box.appendChild(
            detailNote(`${lessonStatusInfo(status).label} — sem ações disponíveis.`)
        );
    }

    container.appendChild(box);
}

function renderReschedules(container) {
    const lesson = detailLesson;
    const section = detailElement("div", "lesson-reschedule-section");
    section.appendChild(detailElement("h3", "", "Remarcações"));

    const pending = detailReschedules.find((item) => item.status === "PENDING");

    if (pending) {
        const card = detailElement("div", "lesson-reschedule");
        card.appendChild(
            detailRow("Novo horário", `${formatLessonDateTime(pending.proposedStartsAt)} · ${formatLessonDuration(pending.proposedDurationMinutes)}`)
        );
        card.appendChild(
            detailRow("Status", RESCHEDULE_STATUS_LABELS[pending.status] ?? pending.status)
        );
        card.appendChild(detailRow("Responde até", formatLessonDateTime(pending.expiresAt)));

        const actions = detailElement("div", "lesson-detail-actions");
        const byMe = pending.requesterId === detailUser?.id;

        if (byMe) {
            actions.appendChild(detailAction("Cancelar proposta", "reschedule-cancel", pending.id));
        } else {
            actions.appendChild(detailAction("Aceitar", "reschedule-accept", pending.id));
            actions.appendChild(detailAction("Recusar", "reschedule-reject", pending.id));
        }

        card.appendChild(actions);
        section.appendChild(card);
    } else {
        section.appendChild(detailNote("Nenhuma proposta pendente."));
    }

    if (lesson.status === "CONFIRMED" && Date.now() < new Date(lesson.startsAt).getTime()) {
        section.appendChild(buildRescheduleForm(lesson));
    }

    const history = detailReschedules.filter((item) => item.status !== "PENDING");
    if (history.length) {
        section.appendChild(detailElement("h3", "", "Histórico de propostas"));
        history.forEach((item) => {
            const row = detailElement("div", "lesson-reschedule");
            row.appendChild(detailRow("Horário proposto", formatLessonDateTime(item.proposedStartsAt)));
            row.appendChild(detailRow("Status", RESCHEDULE_STATUS_LABELS[item.status] ?? item.status));
            section.appendChild(row);
        });
    }

    container.appendChild(section);
}

function formatEventValue(key, value) {
    if (value === null || value === undefined) return "—";

    if (key.includes("StartsAt") || key.includes("EndsAt")) {
        return formatLessonDateTime(value) || String(value);
    }

    if (key.includes("DurationMinutes")) {
        return formatLessonDuration(value) || String(value);
    }

    return String(value);
}

function renderEvent(event) {
    const row = detailElement("div", "lesson-event");

    const top = detailElement("div", "lesson-event-top");
    top.appendChild(
        detailElement("strong", "", LESSON_EVENT_LABELS[event.eventType] ?? event.eventType)
    );
    top.appendChild(detailElement("span", "", formatLessonDateTime(event.createdAt)));
    row.appendChild(top);

    const actor = event.actorId ? "Participante" : "Sistema";
    row.appendChild(
        detailElement("span", "", `${actor}${event.previousStatus && event.newStatus ? ` · ${event.previousStatus} → ${event.newStatus}` : ""}`)
    );

    const entries = Object.entries(event.eventData ?? {});
    if (entries.length) {
        const dataBox = detailElement("div", "lesson-event-data");
        entries.forEach(([key, value]) => {
            dataBox.appendChild(
                detailElement("span", "", `${EVENT_DATA_LABELS[key] ?? key}: ${formatEventValue(key, value)}`)
            );
        });
        row.appendChild(dataBox);
    }

    return row;
}

function renderTimeline(container) {
    const section = detailElement("div", "lesson-timeline-section");
    section.appendChild(detailElement("h3", "", "Histórico"));

    const list = detailElement("div", "lesson-timeline");
    detailEvents.forEach((event) => list.appendChild(renderEvent(event)));
    section.appendChild(list);

    if (detailEventPage < detailEventsTotalPages) {
        const more = detailElement("button", "panel-btn-outline panel-btn-sm", "Carregar mais eventos");
        more.type = "button";
        more.dataset.moreEvents = "1";
        section.appendChild(more);
    }

    container.appendChild(section);
}

function renderDetail() {
    const modal = ensureDetailModal();
    const head = modal.querySelector(".lesson-modal-head");
    const body = modal.querySelector(".lesson-modal-body");
    const lesson = detailLesson;

    head.replaceChildren(
        detailHead(
            `${lesson.subjectName ?? "Aula"} · ${lessonStatusInfo(lessonDisplayStatus(lesson)).label}`,
            `Solicitada em ${formatLessonDateTime(lesson.createdAt)}`
        )
    );
    head.querySelector("[data-detail-close]")?.focus();

    body.replaceChildren();

    const counterpartIsStudent = detailUser?.id === lesson.studentId;
    const counterpart = counterpartIsStudent ? lesson.teacherName : lesson.studentName;

    const grid = detailElement("div", "lesson-detail-grid");
    grid.append(
        detailRow(counterpartIsStudent ? "Professor" : "Aluno", counterpart),
        detailRow("Matéria", lesson.subjectName),
        detailRow("Modalidade", formatLessonMode(lesson.teachingMode)),
        detailRow("Início", formatLessonDateTime(lesson.startsAt)),
        detailRow("Duração", formatLessonDuration(lesson.durationMinutes)),
        detailRow("Término", formatLessonDateTime(lesson.endsAt)),
        detailRow("Valor por hora", formatLessonMoney(lesson.hourlyRate)),
        detailRow("Total", formatLessonMoney(lesson.totalPrice))
    );
    body.appendChild(grid);

    if (lesson.status === "PENDING") {
        body.appendChild(detailNote(LESSON_REQUEST_NOTE));
    }

    renderDetailActions(body);
    renderReschedules(body);
    renderTimeline(body);
}

async function openLessonDetail(lessonId) {
    if (!lessonId) return;

    const modal = ensureDetailModal();
    modal.hidden = false;
    document.body.classList.add("lesson-modal-open");

    detailLessonId = lessonId;
    detailLoading(modal);

    try {
        detailUser = await getOptionalUser();
        detailRating = null;

        const [lesson, events, reschedules, rating] = await Promise.all([
            getLesson(lessonId),
            getLessonEvents(lessonId, { page: 0, size: 20 }),
            listReschedules(lessonId, { page: 0, size: 10 }),
            getLessonRatingOrNull(lessonId).catch(() => null),
        ]);

        detailLesson = lesson;
        detailRating = rating;

        const eventsMeta = lessonPageMeta(events);
        detailEvents = eventsMeta.content;
        detailEventPage = 1;
        detailEventsTotalPages = eventsMeta.totalPages;

        detailReschedules = lessonPageMeta(reschedules).content;

        renderDetail();
    } catch (error) {
        detailError(modal, error);
    }
}

async function loadMoreEvents(button) {
    if (detailBusy) return;
    detailBusy = true;
    button.disabled = true;

    try {
        const data = await getLessonEvents(detailLessonId, {
            page: detailEventPage,
            size: 20,
        });
        const meta = lessonPageMeta(data);

        detailEvents.push(...meta.content);
        detailEventPage += 1;
        detailEventsTotalPages = meta.totalPages;

        renderDetail();
    } catch (error) {
        button.textContent = "Não foi possível carregar. Tente de novo.";
        button.disabled = false;
    } finally {
        detailBusy = false;
    }
}

async function runDetailAction(button) {
    if (!detailLessonId) return;

    const action = button.dataset.detailAction;
    const value = button.dataset.detailValue;

    button.disabled = true;

    try {
        if (action === "confirm") await confirmLesson(value);
        if (action === "reject") await rejectLesson(value);
        if (action === "cancel") await cancelLesson(value);
        if (action === "completion-request") await requestCompletion(value);
        if (action === "completion-confirm") await confirmCompletion(value);
        if (action === "completion-dispute") await disputeCompletion(value);
        if (action === "reschedule-accept") await acceptReschedule(value);
        if (action === "reschedule-reject") await rejectReschedule(value);
        if (action === "reschedule-cancel") await cancelReschedule(value);

        await openLessonDetail(detailLessonId);
        document.dispatchEvent(new CustomEvent("lessons:refresh"));
    } catch (error) {
        const modal = ensureDetailModal();
        const body = modal.querySelector(".lesson-modal-body");
        let feedback = body.querySelector(".lesson-inline-feedback");

        if (!feedback) {
            feedback = detailElement("p", "lesson-inline-feedback");
            body.prepend(feedback);
        }

        feedback.textContent = apiErrorMessage(error);
        feedback.hidden = false;
        button.disabled = false;
    }
}

async function submitReschedule(form) {
    if (!detailLesson || !detailLessonId) return;

    const feedback = form.querySelector(".lesson-inline-feedback");
    const submit = form.querySelector('button[type="submit"]');

    const date = form.querySelector('[name="date"]').value;
    const time = form.querySelector('[name="time"]').value;
    const duration = Number(form.querySelector('[name="duration"]').value);

    const proposedStartsAt = localDateTimeToInstant(date, time);
    const invalid = validateRescheduleSlot(detailLesson, proposedStartsAt, duration);

    feedback.textContent = invalid;
    feedback.hidden = !invalid;
    if (invalid) return;

    submit.disabled = true;
    submit.textContent = "Enviando...";

    try {
        await requestReschedule(detailLessonId, {
            proposedStartsAt,
            proposedDurationMinutes: duration,
        });

        await openLessonDetail(detailLessonId);
        document.dispatchEvent(new CustomEvent("lessons:refresh"));
    } catch (error) {
        feedback.textContent = apiErrorMessage(error);
        feedback.hidden = false;
        submit.disabled = false;
        submit.textContent = "Propor novo horário";
    }
}

function ensureRatingModal() {
    let modal = document.getElementById("lessonRatingModal");
    if (modal) return modal;

    modal = detailElement("div", "rating-modal-backdrop");
    modal.id = "lessonRatingModal";
    modal.hidden = true;

    const dialog = detailElement("div", "rating-modal");
    dialog.setAttribute("role", "dialog");
    dialog.setAttribute("aria-modal", "true");
    dialog.setAttribute("aria-labelledby", "ratingModalTitle");

    const head = detailElement("div", "rating-modal-head");
    const title = detailElement("h2", "", "Avaliar professor");
    title.id = "ratingModalTitle";

    const close = detailElement("button", "rating-modal-close", "×");
    close.type = "button";
    close.setAttribute("aria-label", "Fechar avaliação");
    close.dataset.ratingClose = "1";

    head.append(title, close);

    const body = detailElement("div", "rating-modal-body");
    body.appendChild(
        detailElement(
            "p",
            "rating-modal-subtitle",
            `Como foi a aula com ${detailLesson?.teacherName ?? "seu professor"}?`
        )
    );

    const stars = detailElement("div", "rating-stars");

    for (let star = 1; star <= 5; star += 1) {
        const group = detailElement("span", "rating-star");

        [star - 0.5, star].forEach((value, index) => {
            const zone = detailElement(
                "button",
                `rating-star-half ${index === 0 ? "rating-star-left" : "rating-star-right"}`
            );
            zone.type = "button";
            zone.dataset.ratingValue = String(value);
            zone.setAttribute("aria-label", `${ratingText(value)} de 5`);

            const icon = detailElement("i", "bx bxs-star");
            icon.setAttribute("aria-hidden", "true");
            zone.appendChild(icon);

            if (value < 1) {
                zone.disabled = true;
                zone.tabIndex = -1;
                zone.title = "A menor nota é 1,0";
            }

            group.appendChild(zone);
        });

        stars.appendChild(group);
    }

    body.appendChild(stars);
    body.appendChild(
        detailElement(
            "p",
            "rating-modal-hint",
            "Notas de 1,0 a 5,0, em intervalos de 0,5."
        )
    );

    const feedback = detailElement("p", "rating-inline-feedback");
    feedback.hidden = true;
    body.appendChild(feedback);

    const submit = detailElement("button", "panel-btn-outline", "Enviar avaliação");
    submit.type = "button";
    submit.dataset.ratingSubmit = "1";
    body.appendChild(submit);

    dialog.append(head, body);
    modal.appendChild(dialog);
    (detailHost ?? document.body).appendChild(modal);

    return modal;
}

function applyRatingSelection(value) {
    const modal = document.getElementById("lessonRatingModal");
    if (!modal) return;

    modal.querySelectorAll("[data-rating-value]").forEach((zone) => {
        const zoneValue = Number(zone.dataset.ratingValue);
        const selected = Number.isFinite(value) && zoneValue <= value;

        zone.classList.toggle("is-selected", selected);
        zone.setAttribute(
            "aria-pressed",
            String(selected && zoneValue === value)
        );
    });
}

function openRatingModal() {
    if (!detailLesson || !detailLessonId) return;

    const modal = ensureRatingModal();
    ratingChoice = null;
    ratingBusy = false;
    applyRatingSelection(null);

    const subtitle = modal.querySelector(".rating-modal-subtitle");
    if (subtitle) {
        subtitle.textContent =
            `Como foi a aula com ${detailLesson.teacherName ?? "seu professor"}?`;
    }

    const feedback = modal.querySelector(".rating-inline-feedback");
    if (feedback) feedback.hidden = true;

    const submit = modal.querySelector("[data-rating-submit]");
    if (submit) {
        submit.disabled = false;
        submit.textContent = "Enviar avaliação";
    }

    modal.hidden = false;
    modal.querySelector("[data-rating-value]:not([disabled])")?.focus();
}

function closeRatingModal() {
    const modal = document.getElementById("lessonRatingModal");
    if (!modal || modal.hidden) return;
    modal.hidden = true;
}

async function submitRating(button) {
    if (!detailLessonId || ratingBusy) return;

    const modal = button.closest(".rating-modal-backdrop");
    const feedback = modal?.querySelector(".rating-inline-feedback");

    if (ratingChoice === null) {
        if (feedback) {
            feedback.textContent = "Escolha uma nota de 1,0 a 5,0.";
            feedback.hidden = false;
        }
        return;
    }

    ratingBusy = true;
    button.disabled = true;
    button.textContent = "Enviando...";

    try {
        await createLessonRating(detailLessonId, ratingChoice);
        closeRatingModal();
        await openLessonDetail(detailLessonId);
        document.dispatchEvent(new CustomEvent("lessons:refresh"));
    } catch (error) {
        if (feedback) {
            feedback.textContent = apiErrorMessage(error);
            feedback.hidden = false;
        }
        button.disabled = false;
        button.textContent = "Enviar avaliação";
    } finally {
        ratingBusy = false;
    }
}

document.addEventListener("click", (event) => {
    const ratingModal = event.target.closest(".rating-modal-backdrop");
    if (ratingModal) {
        if (
            event.target === ratingModal ||
            event.target.closest("[data-rating-close]")
        ) {
            closeRatingModal();
            return;
        }

        const zone = event.target.closest("[data-rating-value]");
        if (zone && !zone.disabled) {
            ratingChoice = Number(zone.dataset.ratingValue);
            applyRatingSelection(ratingChoice);
            return;
        }

        const submit = event.target.closest("[data-rating-submit]");
        if (submit) {
            submitRating(submit);
            return;
        }

        return;
    }

    const backdrop = event.target.closest(".lesson-modal-backdrop");
    if (backdrop && event.target === backdrop) {
        closeDetail();
        return;
    }

    if (event.target.closest("[data-detail-close]")) {
        closeDetail();
        return;
    }

    const detailButton = event.target.closest("[data-detail-lesson]");
    if (detailButton) {
        openLessonDetail(detailButton.dataset.detailLesson);
        return;
    }

    if (event.target.closest('[data-detail-action="rating-open"]')) {
        openRatingModal();
        return;
    }

    const actionButton = event.target.closest("[data-detail-action]");
    if (actionButton) {
        runDetailAction(actionButton);
        return;
    }

    const moreButton = event.target.closest("[data-more-events]");
    if (moreButton) {
        loadMoreEvents(moreButton);
    }
});

document.addEventListener("keydown", (event) => {
    if (event.key !== "Escape") return;

    const ratingModal = document.getElementById("lessonRatingModal");
    if (ratingModal && !ratingModal.hidden) {
        closeRatingModal();
        return;
    }

    closeDetail();
});

document.addEventListener("submit", (event) => {
    if (event.target.matches(".lesson-reschedule-form")) {
        event.preventDefault();
        submitReschedule(event.target);
    }
});

document.addEventListener("DOMContentLoaded", () => {
    const lessonId = new URLSearchParams(window.location.search).get("aula");
    if (lessonId) openLessonDetail(lessonId);
});