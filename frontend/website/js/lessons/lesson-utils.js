const LESSON_TIME_ZONE = "America/Sao_Paulo";
const LESSON_REQUEST_NOTE = "Solicitação enviada. O professor tem até 48 horas para responder. Acompanhe o status abaixo.";

const LESSON_STATUS = Object.freeze({
    PENDING: {
        label: "Pendente",
        className: "lesson-status-pending",
        icon: "bx-time-five",
    },
    CONFIRMED: {
        label: "Confirmada",
        className: "lesson-status-confirmed",
        icon: "bx-check-circle",
    },
    REJECTED: {
        label: "Recusada",
        className: "lesson-status-rejected",
        icon: "bx-x-circle",
    },
    CANCELLED: {
        label: "Cancelada",
        className: "lesson-status-cancelled",
        icon: "bx-x",
    },
    EXPIRED: {
        label: "Expirada",
        className: "lesson-status-expired",
        icon: "bx-error-circle",
    },
    COMPLETION_PENDING: {
        label: "Aguardando conclusão",
        className: "lesson-status-completion",
        icon: "bx-hourglass",
    },
    COMPLETED: {
        label: "Concluída",
        className: "lesson-status-completed",
        icon: "bx-check-double",
    },
    DISPUTED: {
        label: "Em disputa",
        className: "lesson-status-disputed",
        icon: "bx-error",
    },
    IN_PROGRESS: {
        label: "EM AULA",
        className: "lesson-status-in-progress",
        icon: "bx-play-circle",
    },
});

function formatFileSize(bytes) {
    const n = Number(bytes || 0);
    if (n < 1024) return `${n} B`;
    if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`;
    return `${(n / (1024 * 1024)).toFixed(2)} MB`;
}

const LESSON_DURATION_OPTIONS = Object.freeze([60, 90, 120, 150, 180, 210, 240]);

function lessonLocalParts(value = new Date()) {
    const date = value instanceof Date ? value : new Date(value);

    const parts = new Intl.DateTimeFormat("pt-BR", {
        timeZone: LESSON_TIME_ZONE,
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit",
        second: "2-digit",
        hourCycle: "h23",
    }).formatToParts(date);

    const result = {};

    parts.forEach((part) => {
        if (part.type !== "literal") result[part.type] = part.value;
    });

    return result;
}

function lessonLocalDate(value = new Date()) {
    const parts = lessonLocalParts(value);
    return `${parts.year}-${parts.month}-${parts.day}`;
}

function lessonMinDate() {
    return lessonLocalDate(new Date(Date.now() + 2 * 60 * 60 * 1000));
}

function lessonTimeOptions() {
    const options = [];

    for (let hour = 0; hour < 24; hour += 1) {
        const prefix = String(hour).padStart(2, "0");
        options.push(`${prefix}:00`);
        options.push(`${prefix}:30`);
    }

    return options;
}

function localDateTimeToInstant(dateValue, timeValue) {
    if (!dateValue || !timeValue) return "";

    const dateParts = String(dateValue).split("-").map(Number);
    const timeParts = String(timeValue).split(":").map(Number);

    const [year, month, day] = dateParts;
    const [hour, minute] = timeParts;

    if (
        ![year, month, day, hour, minute].every(Number.isFinite)
    ) {
        return "";
    }

    const utc = new Date(
        Date.UTC(year, month - 1, day, hour + 3, minute, 0, 0)
    );

    return utc.toISOString();
}

function validateLessonSlot(instant, durationMinutes) {
    const date = new Date(instant);

    if (Number.isNaN(date.getTime())) {
        return "Informe uma data e um horário válidos.";
    }

    const duration = Number(durationMinutes);

    if (
        !Number.isInteger(duration)
        || duration < 60
        || duration > 240
        || duration % 30 !== 0
    ) {
        return "A duração deve ser de 60 a 240 minutos, em intervalos de 30.";
    }

    const now = Date.now();
    const starts = date.getTime();

    if (starts < now + 2 * 60 * 60 * 1000) {
        return "A aula deve ser solicitada com pelo menos 2 horas de antecedência.";
    }

    if (starts > now + 60 * 24 * 60 * 60 * 1000) {
        return "A aula não pode ser agendada com mais de 60 dias de antecedência.";
    }

    const local = lessonLocalParts(date);
    const minute = Number(local.minute);
    const second = Number(local.second);

    if ((minute !== 0 && minute !== 30) || second !== 0) {
        return "O horário deve começar em intervalos de 30 minutos.";
    }

    return "";
}

function formatLessonDate(value) {
    if (!value) return "";

    return new Intl.DateTimeFormat("pt-BR", {
        timeZone: LESSON_TIME_ZONE,
        day: "2-digit",
        month: "short",
    }).format(new Date(value));
}

function formatLessonTime(value) {
    if (!value) return "";

    return new Intl.DateTimeFormat("pt-BR", {
        timeZone: LESSON_TIME_ZONE,
        hour: "2-digit",
        minute: "2-digit",
        hourCycle: "h23",
    }).format(new Date(value));
}

function formatLessonDateTime(value) {
    if (!value) return "";
    return `${formatLessonDate(value)} · ${formatLessonTime(value)}`;
}

function formatLessonDuration(minutes) {
    const total = Number(minutes);

    if (!Number.isFinite(total) || total <= 0) return "";

    const hours = Math.floor(total / 60);
    const minutesLeft = total % 60;

    if (hours === 0) return `${minutesLeft}min`;
    if (minutesLeft === 0) return `${hours}h`;

    return `${hours}h${String(minutesLeft).padStart(2, "0")}`;
}

function formatLessonMoney(value) {
    const parsed = Number(value);
    const safe = Number.isFinite(parsed) ? parsed : 0;

    return `R$ ${safe.toFixed(2).replace(".", ",")}`;
}

function formatLessonMode(mode) {
    if (mode === "ONLINE") return "Online";
    if (mode === "IN_PERSON") return "Presencial";
    return String(mode ?? "");
}

function ratingText(value) {
    if (value === null || value === undefined || value === "") return null;

    const parsed = Number(value);
    if (!Number.isFinite(parsed)) return null;

    return parsed.toLocaleString("pt-BR", {
        minimumFractionDigits: 1,
        maximumFractionDigits: 1,
    });
}

function lessonStatusInfo(status) {
    return LESSON_STATUS[status] ?? {
        label: String(status ?? ""),
        className: "lesson-status-default",
        icon: "bx-circle",
    };
}

function lessonStatusBadge(status) {
    const info = lessonStatusInfo(status);

    const badge = document.createElement("span");
    badge.className = `lesson-status ${info.className}`;
    badge.innerHTML = `<i class='bx ${info.icon}' aria-hidden="true"></i>`;

    const label = document.createElement("span");
    label.textContent = info.label;
    badge.appendChild(label);

    return badge;
}

function lessonInProgress(lesson) {
    if (lesson?.status !== "CONFIRMED") return false;

    const starts = lesson?.startsAt ? new Date(lesson.startsAt).getTime() : NaN;
    const ends = lesson?.endsAt ? new Date(lesson.endsAt).getTime() : NaN;
    if (!Number.isFinite(starts) || !Number.isFinite(ends)) return false;

    const now = Date.now();
    return now >= starts && now < ends;
}

function lessonDisplayStatus(lesson) {
    return lessonInProgress(lesson) ? "IN_PROGRESS" : lesson?.status;
}

function lessonIsFinal(status) {
    return [
        "REJECTED",
        "CANCELLED",
        "EXPIRED",
        "COMPLETED",
        "DISPUTED",
    ].includes(status);
}

function lessonResponseExpired(lesson) {
    const now = Date.now();
    const expires = lesson?.expiresAt
        ? new Date(lesson.expiresAt).getTime()
        : Infinity;
    const starts = lesson?.startsAt
        ? new Date(lesson.startsAt).getTime()
        : Infinity;

    return now >= expires || now >= starts;
}

function lessonPageMeta(data) {
    const page = data?.page ?? data ?? {};
    const content = Array.isArray(data?.content) ? data.content : [];

    return {
        content,
        number: Number(page.number ?? 0),
        size: Number(page.size ?? content.length ?? 10),
        totalElements: Number(page.totalElements ?? content.length ?? 0),
        totalPages: Number(page.totalPages ?? 0),
    };
}

function apiErrorMessage(error) {
    if (error instanceof TypeError) {
        return "Não foi possível conectar à API. Verifique se o backend está rodando em localhost:8080.";
    }

    if (error instanceof ApiError) {
        const errors = error.validationErrors ?? {};
        const firstValidation = Object.values(errors)[0];

        return firstValidation || error.message || "Erro inesperado.";
    }

    return error?.message || "Não foi possível concluir a operação.";
}