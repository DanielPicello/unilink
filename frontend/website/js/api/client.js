const DEMO_ENABLED = true;
const API_BASE = "http://localhost:8080/api/v1";

class ApiError extends Error {
    constructor(status, message, validationErrors = {}) {
        super(message);
        this.status = status;
        this.validationErrors = validationErrors;
    }
}

async function apiRequest(path, { method = "GET", body } = {}) {
    const isFormData = typeof FormData !== "undefined" && body instanceof FormData;

    const response = await fetch(`${API_BASE}${path}`, {
        method,
        credentials: "include",
        headers: body && !isFormData ? { "Content-Type": "application/json" } : undefined,
        body: isFormData ? body : body ? JSON.stringify(body) : undefined,
    });

    if (response.status === 204) return null;

    const data = await response.json().catch(() => null);
    if (!response.ok) {
        throw new ApiError(
            response.status,
            data?.message ?? "Erro inesperado.",
            data?.validationErrors
        );
    }
    return data;
}

function login(email, password) {
    return apiRequest("/auth/login", {
        method: "POST",
        body: { email, password },
    });
}

function registerStudent(payload) {
    return apiRequest("/auth/register/student", {
        method: "POST",
        body: payload,
    });
}

function registerTeacher(payload) {
    return apiRequest("/auth/register/teacher", {
        method: "POST",
        body: payload,
    });
}

function registerCompany(payload) {
    return apiRequest("/auth/register/company", {
        method: "POST",
        body: payload,
    });
}

function getCurrentUser() {
    return apiRequest("/auth/me");
}

function getProfilePhoto() {
    return apiRequest("/profile/photo");
}

function saveProfilePhoto(file) {
    const formData = new FormData();
    formData.append("photo", file);
    return apiRequest("/profile/photo", { method: "PUT", body: formData });
}

function deleteProfilePhoto() {
    return apiRequest("/profile/photo", { method: "DELETE" });
}

function saveTeacherSubjectModes(subjects) {
    return apiRequest("/profile/teacher/subject-modes", {
        method: "PUT",
        body: { subjects },
    });
}

function saveTeacherVisibility(isPublic) {
    return apiRequest("/profile/teacher/visibility", {
        method: "PUT",
        body: { isPublic },
    });
}

function logout() {
    return apiRequest("/auth/logout", { method: "POST" });
}

function updatePersonalProfile(payload) {
    return apiRequest("/profile/personal", { method: "PUT", body: payload });
}

function updateStudentProfile(payload) {
    return apiRequest("/profile/student", { method: "PUT", body: payload });
}

function updateTeacherProfile(payload) {
    return apiRequest("/profile/teacher", { method: "PUT", body: payload });
}

function updateCompanyProfile(payload) {
    return apiRequest("/profile/company", { method: "PUT", body: payload });
}

function changePassword(payload) {
    return apiRequest("/auth/password", { method: "PATCH", body: payload });
}

function deleteAccount(payload) {
    return apiRequest("/auth/account", { method: "DELETE", body: payload });
}

function addTeacherProfile(payload) {
    return apiRequest("/profile/teacher", { method: "POST", body: payload });
}

function addStudentProfile(payload) {
    return apiRequest("/profile/student", { method: "POST", body: payload });
}

function removeTeacherProfile() {
    return apiRequest("/profile/teacher", { method: "DELETE" });
}

function removeStudentProfile() {
    return apiRequest("/profile/student", { method: "DELETE" });
}

async function getOptionalUser() {
    try {
        return await getCurrentUser();
    } catch (error) {
        if (error instanceof ApiError && error.status === 401) return null;
        throw error;
    }
}

function searchTeachers(params = {}) {
    const query = new URLSearchParams();

    Object.entries(params).forEach(([key, value]) => {
        if (value !== null && value !== undefined && value !== "") {
            query.set(key, value);
        }
    });

    return apiRequest(`/teachers?${query.toString()}`);
}

function getTeacher(teacherId) {
    return apiRequest(`/teachers/${encodeURIComponent(teacherId)}`);
}

function listFavoriteTeachers({ page = 0, size = 12 } = {}) {
    const query = new URLSearchParams({
        page: String(page),
        size: String(size),
    });

    return apiRequest(`/students/me/favorites?${query.toString()}`);
}

function getFavoriteTeacherStatus(teacherIds) {
    if (!Array.isArray(teacherIds) || teacherIds.length === 0) {
        return Promise.resolve([]);
    }

    const query = new URLSearchParams();
    teacherIds.forEach((id) => query.append("teacherIds", id));

    return apiRequest(`/students/me/favorites/status?${query.toString()}`);
}

function addFavoriteTeacher(teacherId) {
    return apiRequest(
        `/students/me/favorites/${encodeURIComponent(teacherId)}`,
        { method: "POST" }
    );
}

function removeFavoriteTeacher(teacherId) {
    return apiRequest(
        `/students/me/favorites/${encodeURIComponent(teacherId)}`,
        { method: "DELETE" }
    );
}

function buildApiQuery(params = {}) {
    const query = new URLSearchParams();

    Object.entries(params).forEach(([key, value]) => {
        if (value !== null && value !== undefined && value !== "") {
            query.set(key, String(value));
        }
    });

    const text = query.toString();
    return text ? `?${text}` : "";
}

function requestLesson(payload) {
    return apiRequest("/lessons", {
        method: "POST",
        body: payload,
    });
}

function listStudentLessons({ status, page = 0, size = 10 } = {}) {
    return apiRequest(
        `/lessons/student${buildApiQuery({ status, page, size })}`
    );
}

function listTeacherLessons({ status, page = 0, size = 10 } = {}) {
    return apiRequest(
        `/lessons/teacher${buildApiQuery({ status, page, size })}`
    );
}

function getLesson(lessonId) {
    return apiRequest(`/lessons/${encodeURIComponent(lessonId)}`);
}

function getLessonEvents(lessonId, { page = 0, size = 20 } = {}) {
    return apiRequest(
        `/lessons/${encodeURIComponent(lessonId)}/events${buildApiQuery({ page, size })}`
    );
}

function confirmLesson(lessonId) {
    return apiRequest(
        `/lessons/${encodeURIComponent(lessonId)}/confirm`,
        { method: "POST" }
    );
}

function rejectLesson(lessonId) {
    return apiRequest(
        `/lessons/${encodeURIComponent(lessonId)}/reject`,
        { method: "POST" }
    );
}

function cancelLesson(lessonId) {
    return apiRequest(
        `/lessons/${encodeURIComponent(lessonId)}/cancel`,
        { method: "POST" }
    );
}

function requestReschedule(lessonId, payload) {
    return apiRequest(
        `/lessons/${encodeURIComponent(lessonId)}/reschedules`,
        { method: "POST", body: payload }
    );
}

function listReschedules(lessonId, { page = 0, size = 10 } = {}) {
    return apiRequest(
        `/lessons/${encodeURIComponent(lessonId)}/reschedules${buildApiQuery({ page, size })}`
    );
}

function acceptReschedule(requestId) {
    return apiRequest(
        `/lesson-reschedules/${encodeURIComponent(requestId)}/accept`,
        { method: "POST" }
    );
}

function rejectReschedule(requestId) {
    return apiRequest(
        `/lesson-reschedules/${encodeURIComponent(requestId)}/reject`,
        { method: "POST" }
    );
}

function cancelReschedule(requestId) {
    return apiRequest(
        `/lesson-reschedules/${encodeURIComponent(requestId)}/cancel`,
        { method: "POST" }
    );
}

function requestCompletion(lessonId) {
    return apiRequest(
        `/lessons/${encodeURIComponent(lessonId)}/completion/request`,
        { method: "POST" }
    );
}

function confirmCompletion(lessonId) {
    return apiRequest(
        `/lessons/${encodeURIComponent(lessonId)}/completion/confirm`,
        { method: "POST" }
    );
}

function disputeCompletion(lessonId) {
    return apiRequest(
        `/lessons/${encodeURIComponent(lessonId)}/completion/dispute`,
        { method: "POST" }
    );
}

function getStudentLessonMetrics() {
    return apiRequest("/lessons/student/metrics");
}

function getTeacherLessonMetrics() {
    return apiRequest("/lessons/teacher/metrics");
}

function getLessonRating(lessonId) {
    return apiRequest(`/lessons/${encodeURIComponent(lessonId)}/rating`);
}

async function getLessonRatingOrNull(lessonId) {
    try {
        return await getLessonRating(lessonId);
    } catch (error) {
        if (error instanceof ApiError && error.status === 404) return null;
        throw error;
    }
}

function createLessonRating(lessonId, rating) {
    return apiRequest(`/lessons/${encodeURIComponent(lessonId)}/rating`, {
        method: "POST",
        body: { rating: Number(rating) },
    });
}

function getTeacherRatingSummary(teacherId) {
    return apiRequest(
        `/teachers/${encodeURIComponent(teacherId)}/rating-summary`
    );
}

function buildTaskQuery(params = {}) {
    const query = new URLSearchParams();

    Object.entries(params).forEach(([key, value]) => {
        if (value === null || value === undefined || value === "") return;
        if (typeof value === "boolean") {
            query.set(key, String(value));
            return;
        }
        query.set(key, value);
    });

    const text = query.toString();
    return text ? `?${text}` : "";
}

function listStudentTasks(params = {}) {
    const query = buildTaskQuery(params);
    return apiRequest(`/student/tasks${query}`);
}

function getStudentTaskSummary() {
    return apiRequest("/student/tasks/summary");
}

function getStudentTask(taskId) {
    return apiRequest(`/student/tasks/${encodeURIComponent(taskId)}`);
}

function createStudentTask(payload) {
    return apiRequest("/student/tasks", {
        method: "POST",
        body: payload,
    });
}

function updateStudentTask(taskId, payload) {
    return apiRequest(`/student/tasks/${encodeURIComponent(taskId)}`, {
        method: "PUT",
        body: payload,
    });
}

function updateStudentTaskStatus(taskId, status) {
    return apiRequest(`/student/tasks/${encodeURIComponent(taskId)}/status`, {
        method: "PATCH",
        body: { status },
    });
}

function deleteStudentTask(taskId) {
    return apiRequest(`/student/tasks/${encodeURIComponent(taskId)}`, {
        method: "DELETE",
    });
}

function buildMaterialsQuery(params = {}) {
    const query = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => {
        if (value === null || value === undefined || value === "") return;
        if (typeof value === "boolean") {
            query.set(key, String(value));
            return;
        }
        query.set(key, String(value));
    });
    const text = query.toString();
    return text ? `?${text}` : "";
}

function sendMaterial(metadata, file) {
    const formData = new FormData();
    formData.append(
        "metadata",
        new Blob([JSON.stringify(metadata)], { type: "application/json" })
    );
    formData.append("file", file);
    return apiRequest("/materials", { method: "POST", body: formData });
}

function getEligibleStudents(teacherSubjectId) {
    const q = buildMaterialsQuery({ teacherSubjectId });
    return apiRequest(`/materials/eligible-students${q}`);
}

function getEligibleTeachers() {
    return apiRequest("/materials/eligible-teachers");
}

function listMaterials(params = {}) {
    const q = buildMaterialsQuery(params);
    return apiRequest(`/materials${q}`);
}

function getMaterial(shareId) {
    return apiRequest(`/materials/${encodeURIComponent(shareId)}`);
}

function getMaterialContentUrl(shareId, { download = false } = {}) {
    const q = download ? "?download=true" : "?download=false";
    return `${API_BASE}/materials/${encodeURIComponent(shareId)}/content${q}`;
}

async function fetchMaterialContentBlob(shareId, { download = false } = {}) {
    const url = getMaterialContentUrl(shareId, { download });
    const response = await fetch(url, { method: "GET", credentials: "include" });
    if (!response.ok) {
        const data = await response.json().catch(() => null);
        throw new ApiError(
            response.status,
            data?.message ?? "Erro ao baixar arquivo.",
            data?.validationErrors
        );
    }
    const blob = await response.blob();
    return { blob, contentType: response.headers.get("content-type") || blob.type };
}

function deleteMaterial(shareId) {
    return apiRequest(`/materials/${encodeURIComponent(shareId)}`, { method: "DELETE" });
}

function getStudentFinanceSummary(month) {
    const query = month ? `?month=${encodeURIComponent(month)}` : "";
    return apiRequest(`/finance/student/summary${query}`);
}

function getStudentFinanceEntries({ month, status, page = 0, size = 20 } = {}) {
    const query = new URLSearchParams();
    if (month) query.set("month", month);
    if (status) query.set("status", status);
    query.set("page", String(page));
    query.set("size", String(size));
    const qs = query.toString();
    return apiRequest(`/finance/student/entries${qs ? `?${qs}` : ""}`);
}

function getTeacherFinanceSummary(month) {
    const query = month ? `?month=${encodeURIComponent(month)}` : "";
    return apiRequest(`/finance/teacher/summary${query}`);
}

function getTeacherFinanceEntries({ month, status, page = 0, size = 20 } = {}) {
    const query = new URLSearchParams();
    if (month) query.set("month", month);
    if (status) query.set("status", status);
    query.set("page", String(page));
    query.set("size", String(size));
    const qs = query.toString();
    return apiRequest(`/finance/teacher/entries${qs ? `?${qs}` : ""}`);
}