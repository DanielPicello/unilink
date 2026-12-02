(function () {
    const ordenarEl = document.getElementById("tarefasResumoOrdenar");
    const listaEl = document.getElementById("tarefasResumoLista");
    const loadingEl = document.getElementById("tarefasResumoLoading");
    const errorEl = document.getElementById("tarefasResumoError");
    const errorTextEl = document.getElementById("tarefasResumoErrorText");
    const retryEl = document.getElementById("tarefasResumoRetry");
    const emptyEl = document.getElementById("tarefasResumoEmpty");
    const progressLabelEl = document.getElementById("tarefasResumoProgressLabel");
    const progressFillEl = document.getElementById("tarefasResumoProgressFill");
    const progressNoteEl = document.getElementById("tarefasResumoProgressNote");

    if (!listaEl) return;

    let carregando = false;

    function setVisible(el, visible) {
        if (!el) return;
        el.hidden = !visible;
    }

    function prioridadePeso(p) {
        if (p === "HIGH") return 3;
        if (p === "MEDIUM") return 2;
        if (p === "LOW") return 1;
        return 0;
    }

    function ordenarItens(itens, modo) {
        const arr = [...itens];
        if (modo === "priority_desc") {
            arr.sort((a, b) => {
                const diff = prioridadePeso(b.priority) - prioridadePeso(a.priority);
                if (diff !== 0) return diff;
                const da = a.dueAt ? new Date(a.dueAt).getTime() : Infinity;
                const db = b.dueAt ? new Date(b.dueAt).getTime() : Infinity;
                return da - db;
            });
            return arr;
        }
        if (modo === "createdAt_desc") {
            arr.sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
            return arr;
        }
        arr.sort((a, b) => {
            const da = a.dueAt ? new Date(a.dueAt).getTime() : Infinity;
            const db = b.dueAt ? new Date(b.dueAt).getTime() : Infinity;
            if (da !== db) return da - db;
            return prioridadePeso(b.priority) - prioridadePeso(a.priority);
        });
        return arr;
    }

    function prazoTexto(task) {
        if (!task.dueAt) return "Sem prazo";
        const now = new Date();
        const due = new Date(task.dueAt);
        const diffMs = due.getTime() - now.getTime();
        const diffDays = Math.ceil(diffMs / (1000 * 60 * 60 * 24));

        if (task.status !== "DONE" && diffMs < 0) {
            return "Atrasada";
        }
        if (diffDays === 0) return "Hoje";
        if (diffDays === 1) return "Amanhã";
        if (diffDays > 1 && diffDays <= 7) return `Em ${diffDays} dias`;
        return due.toLocaleDateString("pt-BR", { day: "2-digit", month: "short" });
    }

    function prioridadeLabel(p) {
        if (p === "HIGH") return "Alta";
        if (p === "LOW") return "Baixa";
        return "Média";
    }

    function criarItem(task) {
        const li = document.createElement("li");
        li.className = "panel-task" + (task.status === "DONE" ? " panel-task-done" : "");
        li.dataset.taskId = task.id;

        const checkbox = document.createElement("button");
        checkbox.type = "button";
        checkbox.className = "panel-task-check";
        checkbox.setAttribute("aria-label", task.status === "DONE" ? "Marcar como não concluída" : "Marcar como concluída");
        checkbox.innerHTML = task.status === "DONE"
            ? "<i class='bx bx-check-circle'></i>"
            : "<i class='bx bx-circle'></i>";
        checkbox.addEventListener("click", () => toggleStatus(task, checkbox));

        const content = document.createElement("div");
        content.className = "panel-task-content";

        const title = document.createElement("span");
        title.className = "panel-task-title";
        title.textContent = task.title || "Sem título";

        const meta = document.createElement("span");
        meta.className = "panel-task-meta";
        const atrasada = task.status !== "DONE" && task.dueAt && new Date(task.dueAt).getTime() < Date.now();
        meta.innerHTML = `
            <span class="panel-task-priority panel-task-priority-${(task.priority || "MEDIUM").toLowerCase()}">${prioridadeLabel(task.priority)}</span>
            <span class="panel-task-due${atrasada ? " panel-task-due-late" : ""}">${prazoTexto(task)}</span>
        `;

        content.append(title, meta);
        li.append(checkbox, content);
        return li;
    }

    async function toggleStatus(task, btn) {
        if (!btn || btn.disabled) return;
        const novoStatus = task.status === "DONE" ? "TODO" : "DONE";
        btn.disabled = true;

        try {
            await updateStudentTaskStatus(task.id, novoStatus);
            await carregar();
        } catch (error) {
            console.error("Erro ao atualizar status da tarefa:", error);
            btn.disabled = false;
        }
    }

    async function carregarResumo() {
        try {
            const summary = await getStudentTaskSummary();
            const weekly = summary?.weekly || {};
            const pct = Number(weekly.completionPercentage ?? 0);
            const total = Number(weekly.totalTasks ?? 0);
            const done = Number(weekly.completedTasks ?? 0);

            if (progressLabelEl) progressLabelEl.textContent = `${pct.toFixed(0)}%`;
            if (progressFillEl) progressFillEl.style.width = `${Math.min(100, Math.max(0, pct))}%`;
            if (progressNoteEl) {
                progressNoteEl.textContent = total > 0
                    ? `${done} de ${total} tarefa${total === 1 ? "" : "s"} na semana`
                    : "Nenhuma tarefa com prazo/criação nesta semana";
            }
        } catch (error) {
            if (progressLabelEl) progressLabelEl.textContent = "—";
            if (progressFillEl) progressFillEl.style.width = "0%";
            if (progressNoteEl) progressNoteEl.textContent = "";
        }
    }

    async function carregar() {
        if (carregando) return;
        carregando = true;

        setVisible(loadingEl, true);
        setVisible(errorEl, false);
        setVisible(emptyEl, false);
        if (listaEl) listaEl.hidden = true;

        try {
            const data = await listStudentTasks({ page: 0, size: 20, sortBy: "createdAt", direction: "DESC" });
            const content = Array.isArray(data?.content) ? data.content : (Array.isArray(data) ? data : []);
            const naoConcluidas = content.filter((t) => t.status !== "DONE");
            const modo = ordenarEl?.value || "dueAt_asc";
            const ordenadas = ordenarItens(naoConcluidas, modo).slice(0, 2);

            setVisible(loadingEl, false);

            if (ordenadas.length === 0) {
                setVisible(emptyEl, true);
                if (listaEl) listaEl.innerHTML = "";
                await carregarResumo();
                carregando = false;
                return;
            }

            if (listaEl) {
                listaEl.innerHTML = "";
                ordenadas.forEach((t) => listaEl.appendChild(criarItem(t)));
                listaEl.hidden = false;
            }
            setVisible(emptyEl, false);

            await carregarResumo();
        } catch (error) {
            console.error("Erro ao carregar tarefas do resumo:", error);
            setVisible(loadingEl, false);
            setVisible(listaEl, false);
            setVisible(emptyEl, false);
            if (errorTextEl) {
                errorTextEl.textContent = (typeof apiErrorMessage === "function")
                    ? apiErrorMessage(error)
                    : "Não foi possível carregar as tarefas.";
            }
            setVisible(errorEl, true);
        } finally {
            carregando = false;
        }
    }

    ordenarEl?.addEventListener("change", carregar);
    retryEl?.addEventListener("click", carregar);

    document.addEventListener("DOMContentLoaded", carregar);
    document.addEventListener("tasks:refresh", carregar);
})();