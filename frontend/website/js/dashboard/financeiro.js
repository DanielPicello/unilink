(function () {
    const sidebar = document.getElementById("panelSidebar");
    const isTeacher = sidebar?.dataset.panel === "professor";

    const els = {
        loading: document.getElementById("financeLoading"),
        error: document.getElementById("financeError"),
        forbidden: document.getElementById("financeForbidden"),
        login: document.getElementById("financeLogin"),
        content: document.getElementById("financeContent"),
        retry: document.getElementById("financeRetry"),
        month: document.getElementById("financeMonth"),
        status: document.getElementById("financeStatus"),
        stats: document.getElementById("financeStats"),
        monthlyList: document.getElementById("financeMonthlyList"),
        entriesSummary: document.getElementById("financeEntriesSummary"),
        entriesList: document.getElementById("financeEntriesList"),
        pager: document.getElementById("financePager"),
    };

    if (!els.content && !els.loading) return;

    const state = {
        month: "",
        status: "",
        page: 0,
        size: 20,
        totalPages: 0,
        totalElements: 0,
        loading: false,
    };

    function setState(ui) {
        [els.loading, els.error, els.forbidden, els.login].forEach((el) => {
            if (el) el.hidden = true;
        });
        if (els.content) els.content.hidden = ui !== "ready";
        const map = {
            loading: els.loading,
            error: els.error,
            forbidden: els.forbidden,
            login: els.login,
        };
        if (map[ui]) map[ui].hidden = false;
    }

    function currentMonthValue() {
        const now = new Date();
        const y = now.getFullYear();
        const m = String(now.getMonth() + 1).padStart(2, "0");
        return `${y}-${m}`;
    }

    function categoryLabel(category) {
        if (category === "COMPLETED") return "Concluído";
        if (category === "DISPUTED") return "Em disputa";
        return "Previsto";
    }

    function categoryBadgeClass(category) {
        if (category === "COMPLETED") return "panel-badge-online";
        if (category === "DISPUTED") return "panel-badge-presencial";
        return "panel-badge-presencial";
    }

    function formatMoney(value) {
        if (typeof formatLessonMoney === "function") return formatLessonMoney(value);
        const n = Number(value || 0);
        return `R$ ${n.toFixed(2).replace(".", ",")}`;
    }

    function renderStats(summary) {
        if (!els.stats || !summary?.selectedMonth) return;
        const sm = summary.selectedMonth;
        const labelPrefix = isTeacher ? "Ganhos" : "Gastos";
        const at = summary.allTime || {};
        const trackedLessons =
            Number(at.expectedLessons || 0) + Number(at.completedLessons || 0) + Number(at.disputedLessons || 0);
        const totalLabel = `Total geral (${isTeacher ? "ganhos" : "gastos"})`;
        const totalValue = `${formatMoney(at.trackedAmount)}`;

        if (typeof renderListStats === "function") {
            renderListStats(els.stats, [
                {
                    icon: "bx-time-five",
                    color: "orange",
                    label: `${labelPrefix} previstos (mês)`,
                    value: `${formatMoney(sm.expectedAmount)} · ${sm.expectedLessons} aula(s)`
                },
                {
                    icon: "bx-check-circle",
                    color: "green",
                    label: `${labelPrefix} concluídos (mês)`,
                    value: `${formatMoney(sm.completedAmount)} · ${sm.completedLessons} aula(s)`
                },
                {
                    icon: "bx-error-circle",
                    color: "red",
                    label: "Em disputa (mês)",
                    value: `${formatMoney(sm.disputedAmount)} · ${sm.disputedLessons} aula(s)`
                },
                {
                    icon: "bx-wallet",
                    color: "green",
                    label: totalLabel,
                    value: totalValue
                },
            ]);
            return;
        }

        els.stats.innerHTML = `
        <div class="fav-stat-card"><i class='bx bx-time-five fav-stat-orange'></i><div><span>${labelPrefix} previstos (mês)</span><strong>${formatMoney(sm.expectedAmount)}</strong><small>${sm.expectedLessons} aula(s)</small></div></div>
        <div class="fav-stat-card"><i class='bx bx-check-circle fav-stat-green'></i><div><span>${labelPrefix} concluídos (mês)</span><strong>${formatMoney(sm.completedAmount)}</strong><small>${sm.completedLessons} aula(s)</small></div></div>
        <div class="fav-stat-card"><i class='bx bx-error-circle fav-stat-red'></i><div><span>Em disputa (mês)</span><strong>${formatMoney(sm.disputedAmount)}</strong><small>${sm.disputedLessons} aula(s)</small></div></div>
        <div class="fav-stat-card"><i class='bx bx-wallet fav-stat-green'></i><div><span>${totalLabel}</span><strong>${formatMoney(at.trackedAmount)}</strong></div></div>
    `;
    }

    function renderMonthly(summary) {
        if (!els.monthlyList) return;
        const list = Array.isArray(summary?.lastSixMonths) ? summary.lastSixMonths : [];
        if (!list.length) {
            els.monthlyList.innerHTML = `<p class="panel-fav-empty">Nenhum dado no período.</p>`;
            return;
        }
        els.monthlyList.innerHTML = "";
        list.forEach((m) => {
            const row = document.createElement("div");
            row.className = "panel-lesson";
            row.innerHTML = `
                <div class="panel-lesson-info">
                    <h4>${m.month}</h4>
                    <span>Previsto: ${formatMoney(m.expectedAmount)} · Concluído: ${formatMoney(m.completedAmount)} · Disputa: ${formatMoney(m.disputedAmount)}</span>
                </div>
                <span class="panel-lesson-price">${formatMoney(m.trackedAmount)}</span>
            `;
            els.monthlyList.appendChild(row);
        });
    }

    function renderEntries(entriesPage) {
        if (!els.entriesList) return;
        const content = Array.isArray(entriesPage?.content) ? entriesPage.content : [];
        state.totalPages = Number(entriesPage?.page?.totalPages ?? entriesPage?.totalPages ?? 0);
        state.totalElements = Number(entriesPage?.page?.totalElements ?? entriesPage?.totalElements ?? content.length);

        if (els.entriesSummary) {
            els.entriesSummary.innerHTML = `<span class="panel-stat-label">${state.totalElements} lançamento(s)</span>`;
        }

        if (!content.length) {
            els.entriesList.innerHTML = `<p class="panel-fav-empty">Nenhum lançamento encontrado para os filtros atuais.</p>`;
            if (els.pager) { els.pager.hidden = true; els.pager.innerHTML = ""; }
            return;
        }

        els.entriesList.innerHTML = "";
        content.forEach((entry) => {
            const card = document.createElement("div");
            card.className = "panel-lesson";

            const info = document.createElement("div");
            info.className = "panel-lesson-info";

            const title = document.createElement("h4");
            const detailHref = isTeacher
                ? `painel-aulas-professor.html?aula=${encodeURIComponent(entry.lessonId)}`
                : `painel-aulas.html?aula=${encodeURIComponent(entry.lessonId)}`;
            title.innerHTML = `<a class="lesson-card-link" href="${detailHref}">${entry.subjectName || "Aula"}</a>`;
            info.appendChild(title);

            const metaParts = [
                entry.counterpartName || (isTeacher ? "Aluno" : "Professor"),
                typeof formatLessonDateTime === "function" ? formatLessonDateTime(entry.startsAt) : (entry.startsAt || ""),
                typeof formatLessonMode === "function" ? formatLessonMode(entry.teachingMode) : (entry.teachingMode || ""),
                entry.durationMinutes ? `${entry.durationMinutes} min` : "",
            ].filter(Boolean);
            const meta = document.createElement("span");
            meta.textContent = metaParts.join(" · ");
            info.appendChild(meta);
            card.appendChild(info);

            const badge = document.createElement("span");
            badge.className = `panel-badge ${categoryBadgeClass(entry.category)}`;
            badge.textContent = categoryLabel(entry.category);
            card.appendChild(badge);

            const price = document.createElement("span");
            price.className = "panel-lesson-price";
            price.textContent = formatMoney(entry.totalPrice);
            card.appendChild(price);

            els.entriesList.appendChild(card);
        });

        renderPager();
    }

    function renderPager() {
        if (!els.pager) return;
        if (!state.totalPages || state.totalPages <= 1) {
            els.pager.hidden = true;
            els.pager.innerHTML = "";
            return;
        }
        els.pager.hidden = false;
        els.pager.innerHTML = `
            <button type="button" class="list-page-btn" id="financePrev" ${state.page <= 0 ? "disabled" : ""} aria-label="Página anterior"><i class='bx bx-chevron-left'></i></button>
            <span class="list-page-info">Página ${state.page + 1} de ${state.totalPages}</span>
            <button type="button" class="list-page-btn" id="financeNext" ${state.page >= state.totalPages - 1 ? "disabled" : ""} aria-label="Próxima página"><i class='bx bx-chevron-right'></i></button>
        `;
        document.getElementById("financePrev")?.addEventListener("click", () => {
            if (state.page > 0) {
                state.page--;
                loadEntries();
            }
        });
        document.getElementById("financeNext")?.addEventListener("click", () => {
            if (state.page < state.totalPages - 1) {
                state.page++;
                loadEntries();
            }
        });
    }

    async function loadSummary() {
        if (isTeacher) return getTeacherFinanceSummary(state.month || undefined);
        return getStudentFinanceSummary(state.month || undefined);
    }

    async function loadEntries() {
        const params = {
            month: state.month || undefined,
            status: state.status || undefined,
            page: state.page,
            size: state.size,
        };
        if (isTeacher) return getTeacherFinanceEntries(params);
        return getStudentFinanceEntries(params);
    }

    async function loadAll() {
        if (state.loading) return;
        state.loading = true;
        setState("loading");
        try {
            const [summary, entriesPage] = await Promise.all([loadSummary(), loadEntries()]);
            renderStats(summary);
            renderMonthly(summary);
            renderEntries(entriesPage);
            setState("ready");
        } catch (e) {
            console.error(e);
            if (e instanceof ApiError && e.status === 401) setState("login");
            else if (e instanceof ApiError && e.status === 403) setState("forbidden");
            else setState("error");
        } finally {
            state.loading = false;
        }
    }

    els.retry?.addEventListener("click", () => loadAll());
    els.month?.addEventListener("change", () => {
        state.month = els.month.value || "";
        state.page = 0;
        loadAll();
    });
    els.status?.addEventListener("change", () => {
        state.status = els.status.value || "";
        state.page = 0;
        loadAll();
    });

    (function init() {
        const defaultMonth = currentMonthValue();
        state.month = defaultMonth;
        if (els.month) els.month.value = defaultMonth;
        loadAll();
    })();
})();