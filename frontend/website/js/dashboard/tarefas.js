(function () {
    const STATUS_FILTERS = [
        { key: "", label: "Todas" },
        { key: "TODO", label: "A fazer" },
        { key: "IN_PROGRESS", label: "Em andamento" },
        { key: "DONE", label: "Concluídas" },
    ];

    const els = {
        stats: document.getElementById("tasksStats"),
        feedback: document.getElementById("tasksActionFeedback"),
        search: document.getElementById("tasksSearch"),
        priority: document.getElementById("tasksPriority"),
        type: document.getElementById("tasksType"),
        statusFilters: document.getElementById("tasksStatusFilters"),
        overdue: document.getElementById("tasksOverdue"),
        withoutDeadline: document.getElementById("tasksWithoutDeadline"),
        sort: document.getElementById("tasksSort"),
        loading: document.getElementById("tasksLoading"),
        empty: document.getElementById("tasksEmpty"),
        error: document.getElementById("tasksError"),
        forbidden: document.getElementById("tasksForbidden"),
        login: document.getElementById("tasksLogin"),
        retry: document.getElementById("tasksRetry"),
        emptyCreate: document.getElementById("tasksEmptyCreate"),
        list: document.getElementById("tasksList"),
        pager: document.getElementById("tasksPager"),
        btnNova: document.getElementById("btnNovaTarefa"),
    };

    let allTasks = [];
    let statusFilter = "";
    let page = 1;
    let teachersFromLessons = [];
    let deleteConfirming = false;

    function setState(state) {
        [els.loading, els.empty, els.error, els.forbidden, els.login].forEach((el) => {
            if (el) el.hidden = true;
        });
        if (!els.list) return;
        if (state === "ready") {
            els.list.hidden = false;
            return;
        }
        els.list.hidden = true;
        const map = {
            loading: els.loading,
            empty: els.empty,
            error: els.error,
            forbidden: els.forbidden,
            login: els.login,
        };
        if (map[state]) map[state].hidden = false;
    }

    function showFeedback(msg) {
        if (!els.feedback) return;
        els.feedback.textContent = msg || "";
        els.feedback.hidden = !msg;
    }

    function prioridadeLabel(p) {
        if (p === "HIGH") return "Alta";
        if (p === "MEDIUM") return "Média";
        return "Baixa";
    }
    function statusLabel(s) {
        if (s === "DONE") return "Concluída";
        if (s === "IN_PROGRESS") return "Em andamento";
        return "A fazer";
    }
    function tipoLabel(t) {
        return t === "PERSONAL" ? "Pessoal" : "Estudo";
    }

    function renderStatusFilters() {
        if (!els.statusFilters) return;
        els.statusFilters.replaceChildren(
            ...STATUS_FILTERS.map(({ key, label }) => {
                const btn = document.createElement("button");
                btn.type = "button";
                btn.className = `lesson-filter-btn${key === statusFilter ? " active" : ""}`;
                btn.textContent = label;
                btn.dataset.status = key;
                return btn;
            })
        );
    }

    function matchesFilters(task) {
        if (statusFilter && task.status !== statusFilter) return false;

        if (els.priority?.value && task.priority !== els.priority.value) return false;
        if (els.type?.value && task.taskType !== els.type.value) return false;

        const now = Date.now();
        const isOverdue = task.status !== "DONE" && task.dueAt && new Date(task.dueAt).getTime() < now;
        if (els.overdue?.checked && !isOverdue) return false;
        if (els.withoutDeadline?.checked && task.dueAt) return false;

        const term = (els.search?.value || "").trim().toLowerCase();
        if (term) {
            const text = `${task.title || ""} ${task.subjectName || ""} ${task.linkedTeacherName || ""} ${task.externalTeacherName || ""}`.toLowerCase();
            if (!text.includes(term)) return false;
        }
        return true;
    }

    function sortTasks(items) {
        const sortVal = els.sort?.value || "dueAt_asc";
        const [sortBy, dirRaw] = sortVal.split("_");
        const dir = (dirRaw || "asc") === "desc" ? -1 : 1;

        const arr = [...items];
        arr.sort((a, b) => {
            let va, vb;
            if (sortBy === "title") {
                va = (a.title || "").toLowerCase();
                vb = (b.title || "").toLowerCase();
                return va.localeCompare(vb, "pt-BR") * dir;
            }
            if (sortBy === "createdAt") {
                va = new Date(a.createdAt || 0).getTime();
                vb = new Date(b.createdAt || 0).getTime();
            } else if (sortBy === "updatedAt") {
                va = new Date(a.updatedAt || 0).getTime();
                vb = new Date(b.updatedAt || 0).getTime();
            } else {
                va = a.dueAt ? new Date(a.dueAt).getTime() : Infinity;
                vb = b.dueAt ? new Date(b.dueAt).getTime() : Infinity;
            }
            if (va < vb) return -1 * dir;
            if (va > vb) return 1 * dir;
            return 0;
        });
        return arr;
    }

    function renderTaskCard(task) {
        const card = document.createElement("div");
        card.className = "panel-lesson";

        const avatar = document.createElement("div");
        avatar.className = "panel-avatar-img panel-fav-avatar";
        const t = (task.title || "?").trim();
        avatar.textContent = t ? t.slice(0, 2).toUpperCase() : "?";
        card.appendChild(avatar);

        const info = document.createElement("div");
        info.className = "panel-lesson-info";

        const title = document.createElement("h4");
        title.textContent = task.title || "Sem título";
        info.appendChild(title);

        const now = Date.now();
        const isOverdue = task.status !== "DONE" && task.dueAt && new Date(task.dueAt).getTime() < now;
        const dueText = task.dueAt
            ? `Prazo: ${new Date(task.dueAt).toLocaleString("pt-BR")}${isOverdue ? " (Atrasada)" : ""}`
            : "Sem prazo";
        const metaParts = [
            tipoLabel(task.taskType),
            `Prioridade: ${prioridadeLabel(task.priority)}`,
            task.subjectName || null,
            task.linkedTeacherName ? `Prof. ${task.linkedTeacherName}` : (task.externalTeacherName ? `Prof. ${task.externalTeacherName}` : null),
            dueText,
        ].filter(Boolean);

        const meta = document.createElement("span");
        meta.textContent = metaParts.join(" · ");
        info.appendChild(meta);

        card.appendChild(info);

        const status = document.createElement("span");
        const statusClass = task.status === "DONE" ? "panel-badge-online" : (task.status === "IN_PROGRESS" ? "panel-badge-presencial" : "panel-badge-online");
        status.className = `panel-badge ${statusClass}`;
        status.textContent = statusLabel(task.status);
        card.appendChild(status);

        const actions = document.createElement("div");
        actions.className = "lesson-actions";

        const editBtn = document.createElement("button");
        editBtn.type = "button";
        editBtn.className = "panel-btn-outline panel-btn-sm";
        editBtn.textContent = "Editar";
        editBtn.addEventListener("click", () => openEditModal(task));
        actions.appendChild(editBtn);

        const toggleBtn = document.createElement("button");
        toggleBtn.type = "button";
        toggleBtn.className = "panel-btn-outline panel-btn-sm";
        toggleBtn.textContent = task.status === "DONE" ? "Reabrir" : "Concluir";
        toggleBtn.addEventListener("click", async () => {
            toggleBtn.disabled = true;
            try {
                await updateStudentTaskStatus(task.id, task.status === "DONE" ? "TODO" : "DONE");
                showFeedback("");
                await loadTasks();
            } catch (e) {
                showFeedback(typeof apiErrorMessage === "function" ? apiErrorMessage(e) : "Não foi possível atualizar o status.");
            } finally {
                toggleBtn.disabled = false;
            }
        });
        actions.appendChild(toggleBtn);

        card.appendChild(actions);
        return card;
    }

    function renderStats(visible) {
        const total = visible.length;
        const todo = visible.filter(t => t.status === "TODO").length;
        const done = visible.filter(t => t.status === "DONE").length;

        if (typeof renderListStats === "function" && els.stats) {
            renderListStats(els.stats, [
                { icon: "bx-list-check", color: "blue", label: "Total (filtrado)", value: total },
                { icon: "bx-time-five", color: "orange", label: "A fazer", value: todo },
                { icon: "bx-check-circle", color: "green", label: "Concluídas", value: done },
            ]);
        } else if (els.stats) {
            els.stats.innerHTML = `
            <div class="fav-stat-card"><i class='bx bx-list-check fav-stat-blue'></i><div><span>Total (filtrado)</span><strong>${total}</strong></div></div>
            <div class="fav-stat-card"><i class='bx bx-time-five fav-stat-orange'></i><div><span>A fazer</span><strong>${todo}</strong></div></div>
            <div class="fav-stat-card"><i class='bx bx-check-circle fav-stat-green'></i><div><span>Concluídas</span><strong>${done}</strong></div></div>
        `;
        }
    }

    function renderList() {
        if (!els.list) return;
        const filtered = sortTasks(allTasks.filter(matchesFilters));
        renderStats(filtered);

        if (!filtered.length) {
            if (typeof renderListPager === "function") {
                renderListPager(els.pager, { page: 1, size: 10, totalPages: 0, totalItems: 0 }, () => { });
            } else if (els.pager) {
                els.pager.hidden = true;
            }
            setState("empty");
            return;
        }

        let model;
        if (typeof listPagerModel === "function") {
            model = listPagerModel(filtered.length, page);
        } else {
            const size = 10;
            const totalPages = Math.max(1, Math.ceil(filtered.length / size));
            model = { page: Math.min(page, totalPages), size, totalPages, totalItems: filtered.length };
        }
        page = model.page;

        const start = (model.page - 1) * model.size;
        const items = filtered.slice(start, start + model.size);

        els.list.replaceChildren(...items.map(renderTaskCard));

        if (typeof renderListPager === "function") {
            renderListPager(els.pager, model, (p) => {
                page = p;
                renderList();
            });
        } else if (els.pager) {
            els.pager.hidden = model.totalPages <= 1;
        }

        setState("ready");
    }

    async function loadTasks() {
        setState("loading");
        showFeedback("");
        try {
            const data = await listStudentTasks({ page: 0, size: 50, sortBy: "createdAt", direction: "DESC" });
            const content = Array.isArray(data?.content) ? data.content : (Array.isArray(data) ? data : []);
            allTasks = content;
            page = 1;
            renderStatusFilters();
            renderList();
        } catch (e) {
            console.error(e);
            if (typeof ApiError !== "undefined" && e instanceof ApiError && e.status === 401) {
                setState("login");
            } else if (typeof ApiError !== "undefined" && e instanceof ApiError && e.status === 403) {
                setState("forbidden");
            } else {
                setState("error");
            }
        }
    }

    async function carregarTeachersFromLessons() {
        try {
            const map = new Map();
            for (let p = 0; p < 2; p++) {
                let data;
                try {
                    data = await listStudentLessons({ page: p, size: 50 });
                } catch (_) {
                    break;
                }
                const content = Array.isArray(data?.content) ? data.content : (Array.isArray(data) ? data : []);
                const pageInfo = data?.page || data || {};
                const totalPages = Number(pageInfo.totalPages ?? 1);
                content.forEach((l) => {
                    if (l && l.teacherId && l.teacherName && !map.has(l.teacherId)) map.set(l.teacherId, l.teacherName);
                });
                if (p + 1 >= totalPages) break;
            }
            teachersFromLessons = Array.from(map.entries())
                .map(([teacherId, teacherName]) => ({ teacherId, teacherName }))
                .sort((a, b) => String(a.teacherName).localeCompare(String(b.teacherName), "pt-BR"));
        } catch (_) {
            teachersFromLessons = [];
        }
    }

    const modal = document.getElementById("taskModalBackdrop");
    const form = document.getElementById("taskForm");
    const modalTitle = document.getElementById("taskModalTitle");
    const taskIdEl = document.getElementById("taskId");
    const taskTitleEl = document.getElementById("taskTitle");
    const taskDescEl = document.getElementById("taskDescription");
    const taskTypeEl = document.getElementById("taskType");
    const taskPriorityEl = document.getElementById("taskPriority");
    const taskSubjectEl = document.getElementById("taskSubject");
    const taskTeacherModeEl = document.getElementById("taskTeacherMode");
    const taskLinkedTeacherWrap = document.getElementById("taskLinkedTeacherWrap");
    const taskExternalTeacherWrap = document.getElementById("taskExternalTeacherWrap");
    const taskLinkedTeacherEl = document.getElementById("taskLinkedTeacher");
    const taskExternalTeacherEl = document.getElementById("taskExternalTeacher");
    const taskDueAtEl = document.getElementById("taskDueAt");
    const taskFeedbackEl = document.getElementById("taskFormFeedback");
    const taskDeleteBtn = document.getElementById("taskDeleteBtn");

    function showModalFeedback(msg) {
        if (!taskFeedbackEl) return;
        taskFeedbackEl.textContent = msg || "";
        taskFeedbackEl.hidden = !msg;
    }

    function resetDeleteConfirmState() {
        deleteConfirming = false;
        if (taskDeleteBtn) taskDeleteBtn.textContent = "Excluir";
    }

    function toggleStudyFields() {
        const isStudy = taskTypeEl?.value === "STUDY";
        const box = document.getElementById("taskStudyFields");
        if (box) box.hidden = !isStudy;
        if (!isStudy) {
            if (taskSubjectEl) taskSubjectEl.value = "";
            if (taskTeacherModeEl) taskTeacherModeEl.value = "";
            if (taskLinkedTeacherEl) taskLinkedTeacherEl.value = "";
            if (taskExternalTeacherEl) taskExternalTeacherEl.value = "";
            if (taskLinkedTeacherWrap) taskLinkedTeacherWrap.hidden = true;
            if (taskExternalTeacherWrap) taskExternalTeacherWrap.hidden = true;
        }
    }
    function toggleTeacherMode() {
        const mode = taskTeacherModeEl?.value || "";
        if (taskLinkedTeacherWrap) taskLinkedTeacherWrap.hidden = mode !== "linked";
        if (taskExternalTeacherWrap) taskExternalTeacherWrap.hidden = mode !== "external";
        if (mode !== "linked" && taskLinkedTeacherEl) taskLinkedTeacherEl.value = "";
        if (mode !== "external" && taskExternalTeacherEl) taskExternalTeacherEl.value = "";
    }
    function preencherSelectProfessores() {
        if (!taskLinkedTeacherEl) return;
        taskLinkedTeacherEl.innerHTML = '<option value="">Selecione...</option>';
        teachersFromLessons.forEach((t) => {
            const opt = document.createElement("option");
            opt.value = t.teacherId;
            opt.textContent = t.teacherName;
            taskLinkedTeacherEl.appendChild(opt);
        });
    }
    function openCreateModal() {
        modalTitle.textContent = "Nova tarefa";
        taskIdEl.value = "";
        form.reset();
        taskPriorityEl.value = "MEDIUM";
        taskTypeEl.value = "STUDY";
        toggleStudyFields();
        toggleTeacherMode();
        preencherSelectProfessores();
        if (taskDeleteBtn) taskDeleteBtn.hidden = true;
        resetDeleteConfirmState();
        showModalFeedback("");
        if (modal) modal.hidden = false;
    }
    function openEditModal(task) {
        modalTitle.textContent = "Editar tarefa";
        taskIdEl.value = task.id;
        taskTitleEl.value = task.title || "";
        taskDescEl.value = task.description || "";
        taskTypeEl.value = task.taskType || "STUDY";
        taskPriorityEl.value = task.priority || "MEDIUM";
        taskSubjectEl.value = task.subjectName || "";
        taskDueAtEl.value = task.dueAt ? new Date(task.dueAt).toISOString().slice(0, 16) : "";
        preencherSelectProfessores();
        if (task.linkedTeacherId) {
            taskTeacherModeEl.value = "linked";
            taskLinkedTeacherEl.value = task.linkedTeacherId;
            taskExternalTeacherEl.value = "";
        } else if (task.externalTeacherName) {
            taskTeacherModeEl.value = "external";
            taskLinkedTeacherEl.value = "";
            taskExternalTeacherEl.value = task.externalTeacherName;
        } else {
            taskTeacherModeEl.value = "";
            taskLinkedTeacherEl.value = "";
            taskExternalTeacherEl.value = "";
        }
        toggleStudyFields();
        toggleTeacherMode();
        if (taskDeleteBtn) taskDeleteBtn.hidden = false;
        resetDeleteConfirmState();
        showModalFeedback("");
        if (modal) modal.hidden = false;
    }
    function closeModal() {
        resetDeleteConfirmState();
        if (modal) modal.hidden = true;
    }
    function toIsoOrNull(v) {
        if (!v) return null;
        if (typeof localDateTimeToInstant === "function") {
            return localDateTimeToInstant(v.slice(0, 10), v.slice(11, 16));
        }
        const d = new Date(v);
        return Number.isNaN(d.getTime()) ? null : d.toISOString();
    }
    async function submitForm(ev) {
        ev.preventDefault();
        showModalFeedback("");
        resetDeleteConfirmState();
        const id = taskIdEl.value;
        const payload = {
            title: taskTitleEl.value.trim(),
            description: taskDescEl.value.trim() || null,
            taskType: taskTypeEl.value,
            priority: taskPriorityEl.value || "MEDIUM",
            subjectName: null,
            linkedTeacherId: null,
            externalTeacherName: null,
            dueAt: toIsoOrNull(taskDueAtEl.value),
        };
        if (payload.taskType === "STUDY") {
            payload.subjectName = taskSubjectEl.value.trim() || null;
            const mode = taskTeacherModeEl.value;
            if (mode === "linked") payload.linkedTeacherId = taskLinkedTeacherEl.value || null;
            if (mode === "external") payload.externalTeacherName = taskExternalTeacherEl.value.trim() || null;
        }
        try {
            if (id) await updateStudentTask(id, payload);
            else await createStudentTask(payload);
            closeModal();
            await loadTasks();
        } catch (e) {
            showModalFeedback(typeof apiErrorMessage === "function" ? apiErrorMessage(e) : "Não foi possível salvar a tarefa.");
        }
    }
    async function deleteTask() {
        const id = taskIdEl.value;
        if (!id) return;

        if (!deleteConfirming) {
            deleteConfirming = true;
            if (taskDeleteBtn) taskDeleteBtn.textContent = "Confirmar exclusão";
            showModalFeedback("Tem certeza que deseja excluir esta tarefa? Clique em \"Confirmar exclusão\" novamente para prosseguir.");
            return;
        }

        try {
            await deleteStudentTask(id);
            closeModal();
            await loadTasks();
        } catch (e) {
            resetDeleteConfirmState();
            showModalFeedback(typeof apiErrorMessage === "function" ? apiErrorMessage(e) : "Não foi possível excluir a tarefa.");
        }
    }

    els.btnNova?.addEventListener("click", openCreateModal);
    els.emptyCreate?.addEventListener("click", openCreateModal);
    document.getElementById("taskModalClose")?.addEventListener("click", closeModal);
    document.getElementById("taskCancelBtn")?.addEventListener("click", closeModal);
    modal?.addEventListener("click", (e) => { if (e.target === modal) closeModal(); });
    document.addEventListener("keydown", (e) => { if (e.key === "Escape" && modal && !modal.hidden) closeModal(); });
    taskTypeEl?.addEventListener("change", toggleStudyFields);
    taskTeacherModeEl?.addEventListener("change", toggleTeacherMode);
    form?.addEventListener("submit", submitForm);
    taskDeleteBtn?.addEventListener("click", deleteTask);

    els.retry?.addEventListener("click", loadTasks);
    els.statusFilters?.addEventListener("click", (e) => {
        const btn = e.target.closest("[data-status]");
        if (!btn) return;
        statusFilter = btn.dataset.status || "";
        page = 1;
        showFeedback("");
        renderStatusFilters();
        renderList();
    });
    els.search?.addEventListener("input", () => { page = 1; renderList(); });
    [els.priority, els.type, els.sort].forEach((el) => el?.addEventListener("change", () => { page = 1; renderList(); }));
    els.overdue?.addEventListener("change", () => {
        if (els.overdue.checked && els.withoutDeadline) els.withoutDeadline.checked = false;
        page = 1; renderList();
    });
    els.withoutDeadline?.addEventListener("change", () => {
        if (els.withoutDeadline.checked && els.overdue) els.overdue.checked = false;
        page = 1; renderList();
    });

    document.addEventListener("tasks:refresh", loadTasks);

    (async function init() {
        await carregarTeachersFromLessons();
        renderStatusFilters();
        await loadTasks();
    })();
})();