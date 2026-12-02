(function () {
    const els = {
        stats: document.getElementById("materialsStats"),
        statPage: document.getElementById("materialsStatPage"),
        statReceived: document.getElementById("materialsStatReceived"),
        statSent: document.getElementById("materialsStatSent"),
        feedback: document.getElementById("materialsActionFeedback"),
        search: document.getElementById("materialsSearch"),
        sentBy: document.getElementById("materialsSentBy"),
        loading: document.getElementById("materialsLoading"),
        empty: document.getElementById("materialsEmpty"),
        error: document.getElementById("materialsError"),
        forbidden: document.getElementById("materialsForbidden"),
        login: document.getElementById("materialsLogin"),
        retry: document.getElementById("materialsRetry"),
        emptyCreate: document.getElementById("materialsEmptyCreate"),
        list: document.getElementById("materialsList"),
        pager: document.getElementById("materialsPager"),
        btnNovo: document.getElementById("btnNovoMaterial"),
        modalBackdrop: document.getElementById("materialModalBackdrop"),
        modalClose: document.getElementById("materialModalClose"),
        modalCancel: document.getElementById("materialModalCancel"),
        form: document.getElementById("materialForm"),
        subject: document.getElementById("materialSubject"),
        studentsWrap: document.getElementById("materialStudentsWrap"),
        file: document.getElementById("materialFile"),
        note: document.getElementById("materialNote"),
        formFeedback: document.getElementById("materialFormFeedback"),
        submitBtn: document.getElementById("materialSubmitBtn"),
    };

    if (!els.list) return;

    const state = {
        page: 0,
        size: 12,
        totalPages: 0,
        loading: false,
        items: [],
        currentUserId: null,
        teacherSubjects: [],
    };

    function setState(ui) {
        [els.loading, els.empty, els.error, els.forbidden, els.login].forEach((el) => {
            if (el) el.hidden = true;
        });
        if (ui === "ready") {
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
        if (map[ui]) map[ui].hidden = false;
    }

    function showFeedback(msg) {
        if (!els.feedback) return;
        els.feedback.textContent = msg || "";
        els.feedback.hidden = !msg;
    }
    function showFormFeedback(msg) {
        if (!els.formFeedback) return;
        els.formFeedback.textContent = msg || "";
        els.formFeedback.hidden = !msg;
    }

    function formatFileSize(bytes) {
        const n = Number(bytes || 0);
        if (n < 1024) return n + " B";
        if (n < 1024 * 1024) return (n / 1024).toFixed(1) + " KB";
        return (n / (1024 * 1024)).toFixed(2) + " MB";
    }
    function iconByContentType(contentType) {
        const ct = (contentType || "").toLowerCase();
        if (ct.includes("pdf")) return "bx-file";
        if (ct.includes("word") || ct.includes("doc") || ct.includes("officedocument.wordprocessingml")) return "bx-file-blank";
        if (ct.includes("sheet") || ct.includes("excel") || ct.includes("spreadsheetml")) return "bx-spreadsheet";
        if (ct.startsWith("image/")) return "bx-image";
        return "bx-file";
    }
    function normalizePage(data) {
        const content = Array.isArray(data?.content) ? data.content : (Array.isArray(data) ? data : []);
        const pageInfo = data?.page || data || {};
        return {
            content,
            number: Number(pageInfo.number ?? data?.number ?? 0),
            size: Number(pageInfo.size ?? data?.size ?? state.size),
            totalElements: Number(pageInfo.totalElements ?? data?.totalElements ?? content.length),
            totalPages: Number(pageInfo.totalPages ?? data?.totalPages ?? 0),
        };
    }

    function renderStats(items) {
        const sentByMe = items.filter((m) => m.sentByUserId === state.currentUserId).length;
        const received = items.length - sentByMe;

        if (els.statPage) els.statPage.textContent = String(items.length);
        if (els.statReceived) els.statReceived.textContent = String(received);
        if (els.statSent) els.statSent.textContent = String(sentByMe);

        if (!els.statPage && els.stats && typeof renderListStats === "function") {
            renderListStats(els.stats, [
                { icon: "bx-file", color: "blue", label: "Na página", value: items.length },
                { icon: "bx-download", color: "orange", label: "Recebidos", value: received },
                { icon: "bx-upload", color: "green", label: "Enviados por mim", value: sentByMe },
            ]);
        }
    }

    function renderItem(item) {
        const card = document.createElement("div");
        card.className = "panel-lesson";

        const avatar = document.createElement("div");
        avatar.className = "panel-avatar-img panel-fav-avatar material-type-thumb";
        avatar.innerHTML = `<i class='bx ${iconByContentType(item.contentType)}' aria-hidden="true"></i>`;
        card.appendChild(avatar);

        const info = document.createElement("div");
        info.className = "panel-lesson-info";

        const title = document.createElement("h4");
        title.textContent = item.originalFilename || "Arquivo";
        info.appendChild(title);

        const isMine = item.sentByUserId === state.currentUserId;
        const who = isMine
            ? `Enviado por você para ${item.studentName || "Aluno"}`
            : `De ${item.studentName || "Aluno"} para você`;
        const metaText = [
            who,
            item.subjectName || null,
            formatFileSize(item.sizeBytes),
            item.createdAt ? new Date(item.createdAt).toLocaleString("pt-BR") : null,
        ].filter(Boolean).join(" · ");

        const meta = document.createElement("span");
        meta.textContent = metaText;
        info.appendChild(meta);

        if (item.note) {
            const noteEl = document.createElement("p");
            noteEl.className = "lesson-muted";
            noteEl.style.marginTop = "6px";
            noteEl.textContent = item.note.length > 120 ? `${item.note.slice(0, 120)}…` : item.note;
            info.appendChild(noteEl);
        }

        card.appendChild(info);

        const status = document.createElement("span");
        status.className = `panel-badge ${isMine ? "panel-badge-presencial" : "panel-badge-online"}`;
        status.textContent = isMine ? "Enviado" : "Recebido";
        card.appendChild(status);

        const actions = document.createElement("div");
        actions.className = "lesson-actions";

        const openBtn = document.createElement("button");
        openBtn.type = "button";
        openBtn.className = "panel-btn-outline panel-btn-sm";
        openBtn.textContent = "Abrir";
        openBtn.addEventListener("click", () => openMaterial(item, false, openBtn));
        actions.appendChild(openBtn);

        const downloadBtn = document.createElement("button");
        downloadBtn.type = "button";
        downloadBtn.className = "panel-btn-outline panel-btn-sm";
        downloadBtn.textContent = "Baixar";
        downloadBtn.addEventListener("click", () => openMaterial(item, true, downloadBtn));
        actions.appendChild(downloadBtn);

        if (isMine) {
            const delBtn = document.createElement("button");
            delBtn.type = "button";
            delBtn.className = "panel-btn-outline panel-btn-sm";
            delBtn.textContent = "Excluir";
            delBtn.addEventListener("click", () => confirmDeleteInline(item, delBtn, card));
            actions.appendChild(delBtn);
        }

        card.appendChild(actions);
        return card;
    }

    async function openMaterial(item, download, btnEl) {
        if (btnEl) btnEl.disabled = true;
        showFeedback("");
        try {
            const { blob } = await fetchMaterialContentBlob(item.id, { download });
            const url = URL.createObjectURL(blob);
            if (download) {
                const a = document.createElement("a");
                a.href = url;
                a.download = item.originalFilename || "arquivo";
                document.body.appendChild(a);
                a.click();
                a.remove();
            } else {
                window.open(url, "_blank", "noopener,noreferrer");
            }
            setTimeout(() => URL.revokeObjectURL(url), 60_000);
        } catch (e) {
            const msg = (e instanceof ApiError) ? e.message : "Não foi possível abrir o arquivo.";
            showFeedback(msg);
        } finally {
            if (btnEl) btnEl.disabled = false;
        }
    }

    function confirmDeleteInline(item, btnEl, cardEl) {
        if (btnEl.dataset.confirming === "1") return;
        btnEl.dataset.confirming = "1";
        const originalText = btnEl.textContent;
        btnEl.textContent = "Confirmar?";
        btnEl.classList.add("panel-btn-danger");

        const cancel = () => {
            btnEl.dataset.confirming = "0";
            btnEl.textContent = originalText;
            btnEl.classList.remove("panel-btn-danger");
        };
        const onOutside = (ev) => {
            if (!cardEl.contains(ev.target)) {
                cleanup();
                cancel();
            }
        };
        const cleanup = () => document.removeEventListener("click", onOutside, true);

        setTimeout(() => document.addEventListener("click", onOutside, true), 0);

        btnEl.onclick = async () => {
            cleanup();
            btnEl.disabled = true;
            try {
                await deleteMaterial(item.id);
                showFeedback("");
                await loadMaterials();
            } catch (e) {
                const msg = (e instanceof ApiError) ? e.message : "Não foi possível excluir o material.";
                showFeedback(msg);
                cancel();
                btnEl.disabled = false;
                btnEl.onclick = () => confirmDeleteInline(item, btnEl, cardEl);
            }
        };
    }

    function renderPager(meta) {
        if (!els.pager) return;
        const { number, totalPages } = meta;
        if (!totalPages || totalPages <= 1) {
            els.pager.hidden = true;
            els.pager.innerHTML = "";
            return;
        }
        els.pager.hidden = false;
        els.pager.innerHTML = `
            <button type="button" class="list-page-btn" id="matPrev" ${number <= 0 ? "disabled" : ""} aria-label="Página anterior"><i class='bx bx-chevron-left'></i></button>
            <span class="list-page-info">Página ${number + 1} de ${totalPages}</span>
            <button type="button" class="list-page-btn" id="matNext" ${number >= totalPages - 1 ? "disabled" : ""} aria-label="Próxima página"><i class='bx bx-chevron-right'></i></button>
        `;
        document.getElementById("matPrev")?.addEventListener("click", () => {
            if (state.page > 0) { state.page--; loadMaterials(); }
        });
        document.getElementById("matNext")?.addEventListener("click", () => {
            if (state.page < state.totalPages - 1) { state.page++; loadMaterials(); }
        });
    }

    async function loadMaterials() {
        if (state.loading) return;
        state.loading = true;
        setState("loading");
        showFeedback("");

        try {
            if (!state.currentUserId) {
                try {
                    const me = await getCurrentUser();
                    state.currentUserId = me?.id ?? null;
                } catch (_) {
                    state.currentUserId = null;
                }
            }

            const params = { page: state.page, size: state.size };
            if (state.currentUserId) params.teacherId = state.currentUserId;
            const sentByVal = els.sentBy?.value;
            if (sentByVal === "true") params.sentByMe = true;
            if (sentByVal === "false") params.sentByMe = false;

            const term = (els.search?.value || "").trim();
            if (term) params.filename = term;

            const data = await listMaterials(params);
            const meta = normalizePage(data);
            state.items = meta.content;
            state.page = meta.number;
            state.totalPages = meta.totalPages;

            renderStats(state.items);

            if (!state.items.length) {
                setState("empty");
                if (els.pager) { els.pager.hidden = true; els.pager.innerHTML = ""; }
                state.loading = false;
                return;
            }

            els.list.innerHTML = "";
            state.items.forEach((item) => els.list.appendChild(renderItem(item)));
            setState("ready");
            renderPager(meta);
        } catch (e) {
            console.error(e);
            if (e instanceof ApiError && e.status === 401) setState("login");
            else if (e instanceof ApiError && e.status === 403) setState("forbidden");
            else setState("error");
        } finally {
            state.loading = false;
        }
    }

    function getTeacherSubjectsFromUser(user) {
        const tp = user?.teacherProfile;
        if (!tp) return [];
        const raw = Array.isArray(tp.subjects) ? tp.subjects : (Array.isArray(tp.teacherSubjects) ? tp.teacherSubjects : []);
        return raw
            .map((s) => {
                const id = s.id || s.teacherSubjectId || s.subjectId;
                const name = s.subject || s.name || s.subjectName || (typeof s === "string" ? s : "");
                return id && name ? { id, name } : null;
            })
            .filter(Boolean);
    }

    function fillSubjectsSelect(subjects) {
        if (!els.subject) return;
        els.subject.innerHTML = "";
        if (!subjects.length) {
            const opt = document.createElement("option");
            opt.value = "";
            opt.textContent = "Nenhuma matéria cadastrada no perfil";
            els.subject.appendChild(opt);
            return;
        }
        const ph = document.createElement("option");
        ph.value = "";
        ph.textContent = "Selecione a matéria...";
        els.subject.appendChild(ph);
        subjects.forEach((s) => {
            const opt = document.createElement("option");
            opt.value = s.id;
            opt.textContent = s.name;
            els.subject.appendChild(opt);
        });
    }

    async function loadEligibleStudentsForSubject(teacherSubjectId) {
        if (!els.studentsWrap) return;
        els.studentsWrap.innerHTML = '<p class="lesson-muted" style="margin:0; font-size:12px;">Carregando alunos...</p>';
        if (!teacherSubjectId) {
            els.studentsWrap.innerHTML = '<p class="lesson-muted" style="margin:0; font-size:12px;">Escolha uma matéria para carregar os alunos.</p>';
            return;
        }
        try {
            const list = await getEligibleStudents(teacherSubjectId);
            const arr = Array.isArray(list) ? list : [];
            if (!arr.length) {
                els.studentsWrap.innerHTML = '<p class="lesson-muted" style="margin:0; font-size:12px;">Nenhum aluno elegível para esta matéria.</p>';
                return;
            }
            els.studentsWrap.innerHTML = "";
            arr.forEach((st) => {
                const label = document.createElement("label");
                label.style.display = "flex";
                label.style.alignItems = "center";
                label.style.gap = "8px";
                label.style.padding = "4px 0";
                label.style.cursor = "pointer";
                const cb = document.createElement("input");
                cb.type = "checkbox";
                cb.value = st.studentId;
                cb.className = "material-student-cb";
                const span = document.createElement("span");
                span.textContent = st.studentName || "Aluno";
                label.append(cb, span);
                els.studentsWrap.appendChild(label);
            });
        } catch (e) {
            const msg = (e instanceof ApiError) ? e.message : "Não foi possível carregar alunos.";
            els.studentsWrap.innerHTML = `<p class="lesson-muted" style="margin:0; font-size:12px;">${msg}</p>`;
        }
    }

    function openModal() {
        if (!els.modalBackdrop) return;
        showFormFeedback("");
        if (els.form) els.form.reset();
        fillSubjectsSelect(state.teacherSubjects);
        if (els.studentsWrap) {
            els.studentsWrap.innerHTML = '<p class="lesson-muted" style="margin:0; font-size:12px;">Escolha uma matéria para carregar os alunos.</p>';
        }
        els.modalBackdrop.hidden = false;
    }
    function closeModal() {
        if (!els.modalBackdrop) return;
        els.modalBackdrop.hidden = true;
        showFormFeedback("");
    }

    function validateFile(file) {
        const maxBytes = 10 * 1024 * 1024;
        if (!file) return "Selecione um arquivo.";
        if (file.size < 1) return "Arquivo vazio.";
        if (file.size > maxBytes) return "O arquivo deve ter no máximo 10 MB.";
        const allowed = [
            "application/pdf", "image/png", "image/jpeg",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        ];
        const name = (file.name || "").toLowerCase();
        const okExt = name.endsWith(".pdf") || name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".docx") || name.endsWith(".xlsx");
        const okType = allowed.includes(file.type);
        if (!okType && !okExt) return "Tipo não permitido. Use PDF, PNG, JPEG, DOCX ou XLSX.";
        return "";
    }

    async function submitMaterial(ev) {
        ev.preventDefault();
        showFormFeedback("");

        const teacherSubjectId = els.subject?.value;
        if (!teacherSubjectId) {
            showFormFeedback("Selecione uma matéria.");
            return;
        }

        const checked = Array.from(document.querySelectorAll(".material-student-cb:checked")).map((cb) => cb.value);
        if (!checked.length) {
            showFormFeedback("Selecione pelo menos um aluno.");
            return;
        }
        if (checked.length > 100) {
            showFormFeedback("Selecione no máximo 100 alunos.");
            return;
        }

        const file = els.file?.files?.[0];
        const fileErr = validateFile(file);
        if (fileErr) {
            showFormFeedback(fileErr);
            return;
        }

        const metadata = {
            teacherSubjectId,
            studentIds: checked,
            note: (els.note?.value || "").trim() || null,
        };

        if (els.submitBtn) els.submitBtn.disabled = true;
        try {
            await sendMaterial(metadata, file);
            closeModal();
            showFeedback("Material enviado com sucesso.");
            await loadMaterials();
        } catch (e) {
            const msg = (e instanceof ApiError) ? (e.message || "Não foi possível enviar o material.") : "Não foi possível enviar o material.";
            showFormFeedback(msg);
        } finally {
            if (els.submitBtn) els.submitBtn.disabled = false;
        }
    }

    els.btnNovo?.addEventListener("click", openModal);
    els.emptyCreate?.addEventListener("click", openModal);
    els.modalClose?.addEventListener("click", closeModal);
    els.modalCancel?.addEventListener("click", closeModal);
    els.modalBackdrop?.addEventListener("click", (e) => { if (e.target === els.modalBackdrop) closeModal(); });
    document.addEventListener("keydown", (e) => { if (e.key === "Escape" && els.modalBackdrop && !els.modalBackdrop.hidden) closeModal(); });
    els.subject?.addEventListener("change", () => loadEligibleStudentsForSubject(els.subject.value));
    els.form?.addEventListener("submit", submitMaterial);

    els.retry?.addEventListener("click", loadMaterials);
    let searchTimer;
    els.search?.addEventListener("input", () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(() => { state.page = 0; loadMaterials(); }, 400);
    });
    els.sentBy?.addEventListener("change", () => { state.page = 0; loadMaterials(); });

    (async function init() {
        try {
            const me = await getCurrentUser();
            state.currentUserId = me?.id ?? null;
            state.teacherSubjects = getTeacherSubjectsFromUser(me);
        } catch (_) {
            state.currentUserId = null;
            state.teacherSubjects = [];
        }
        await loadMaterials();
    })();
})();