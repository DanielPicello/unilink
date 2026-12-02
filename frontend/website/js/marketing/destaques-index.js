const featuredTeachersGrid = document.getElementById("featuredTeachers");
const featuredTeachersEmpty = document.getElementById("featuredTeachersEmpty");
const heroRatingValue = document.getElementById("heroRatingValue");
const heroRatingCount = document.getElementById("heroRatingCount");

if (featuredTeachersGrid) {
    const FEATURED_LIMIT = 4;
    const MIN_REVIEWS = 5;
    const FALLBACK_GLOBAL_AVERAGE = 4.5;
    const CATALOG_PAGE_SIZE = 50;
    const API_ORIGIN = API_BASE.replace(/\/api\/v1\/?$/, "");

    const MODE_BADGES = {
        ONLINE: { label: "Online", className: "online" },
        IN_PERSON: { label: "Presencial", className: "presencial" },
    };

    function formatRating(value) {
        const number = Number(value);
        return Number.isFinite(number)
            ? number.toFixed(1).replace(".", ",")
            : null;
    }

    function formatRate(value) {
        const number = Number(value);
        if (!Number.isFinite(number)) return "";

        const decimals = Number.isInteger(number) ? 0 : 2;
        return `R$ ${number.toFixed(decimals).replace(".", ",")}/h`;
    }

    async function loadAllTeachers() {
        const teachers = [];
        let page = 0;
        let totalPages = 1;

        while (page < totalPages) {
            const data = await searchTeachers({
                page,
                size: CATALOG_PAGE_SIZE,
            });

            totalPages = data?.page?.totalPages ?? 0;
            teachers.push(...(data?.content ?? []));
            page += 1;
        }

        return teachers;
    }

    function rankTeachers(teachers) {
        const rated = teachers.filter(
            (teacher) =>
                Number(teacher.totalRatings) > 0 &&
                Number(teacher.averageRating) > 0
        );

        if (rated.length === 0) {
            return { featured: [], globalAverage: null, totalReviews: 0 };
        }

        const totalReviews = rated.reduce(
            (sum, teacher) => sum + Number(teacher.totalRatings),
            0
        );

        const globalAverage = totalReviews
            ? rated.reduce(
                (sum, teacher) =>
                    sum +
                    Number(teacher.averageRating) *
                    Number(teacher.totalRatings),
                0
            ) / totalReviews
            : FALLBACK_GLOBAL_AVERAGE;

        function weightedScore(teacher) {
            const reviews = Number(teacher.totalRatings) || 0;
            const average = Number(teacher.averageRating) || 0;

            return (
                (reviews * average + MIN_REVIEWS * globalAverage) /
                (reviews + MIN_REVIEWS)
            );
        }

        const featured = rated
            .slice()
            .sort(
                (a, b) =>
                    weightedScore(b) - weightedScore(a) ||
                    Number(b.totalRatings) - Number(a.totalRatings) ||
                    Number(b.averageRating) - Number(a.averageRating) ||
                    String(a.fullName ?? "").localeCompare(
                        String(b.fullName ?? ""),
                        "pt-BR"
                    )
            )
            .slice(0, FEATURED_LIMIT);

        return { featured, globalAverage, totalReviews };
    }

    function createPhoto(teacher) {
        if (teacher.photoUrl) {
            const img = document.createElement("img");
            img.src = `${API_ORIGIN}${teacher.photoUrl}`;
            img.alt = `Foto de ${teacher.fullName ?? "professor"}`;
            return img;
        }

        const avatar = document.createElement("div");
        avatar.className = "card-teachers-avatar";
        avatar.textContent = initials(teacher.fullName);
        avatar.setAttribute("aria-hidden", "true");
        return avatar;
    }

    function createRating(teacher) {
        const box = document.createElement("span");

        const icon = document.createElement("i");
        icon.className = "bx bxs-star";
        icon.style.color = "#FFC107";
        icon.setAttribute("aria-hidden", "true");
        box.appendChild(icon);

        const nota = formatRating(teacher.averageRating);
        const total = Number(teacher.totalRatings) || 0;

        box.appendChild(document.createTextNode(` ${nota} (${total})`));
        return box;
    }

    function createCard(teacher) {
        const card = document.createElement("article");
        card.className = "card-teachers";
        card.appendChild(createPhoto(teacher));

        const content = document.createElement("div");
        content.className = "card-content";

        const university = document.createElement("span");
        university.className = "university";
        university.textContent = teacher.university ?? "";

        const name = document.createElement("h3");
        name.textContent = teacher.fullName ?? "";

        const course = document.createElement("p");
        course.className = "course";
        course.textContent = teacher.course ?? "";

        const info = document.createElement("div");
        info.className = "info";
        info.appendChild(createRating(teacher));

        const rate = document.createElement("strong");
        rate.textContent = formatRate(teacher.hourlyRate);
        info.appendChild(rate);

        content.append(university, name, course, info);

        const modes = teacher.teachingModes ?? [];

        if (modes.length > 0) {
            const statuses = document.createElement("div");
            statuses.className = "card-teachers-statuses";

            modes.forEach((mode) => {
                const badge = MODE_BADGES[mode];
                if (!badge) return;

                const status = document.createElement("span");
                status.className = `status ${badge.className}`;
                status.textContent = badge.label;
                statuses.appendChild(status);
            });

            if (statuses.childElementCount > 0) {
                content.appendChild(statuses);
            }
        }

        const button = document.createElement("button");
        button.type = "button";
        button.textContent = "Ver Perfil";
        button.addEventListener("click", () => {
            sessionStorage.setItem("unilinkTeacherId", teacher.teacherId);
            window.location.href = `perfil-professor.html?p=${encodeURIComponent(
                teacherSlug(teacher.fullName, teacher.teacherId)
            )}`;
        });
        content.appendChild(button);

        card.appendChild(content);
        return card;
    }

    function renderFeatured(teachers) {
        featuredTeachersGrid.textContent = "";

        teachers.forEach((teacher) => {
            featuredTeachersGrid.appendChild(createCard(teacher));
        });

        featuredTeachersGrid.hidden = teachers.length === 0;

        if (featuredTeachersEmpty) {
            featuredTeachersEmpty.hidden = teachers.length > 0;
        }
    }

    function updateHeroStats(globalAverage, totalReviews) {
        if (!totalReviews) return;

        if (heroRatingValue && Number.isFinite(globalAverage)) {
            heroRatingValue.textContent = formatRating(globalAverage);
        }

        if (heroRatingCount) {
            heroRatingCount.textContent =
                totalReviews === 1
                    ? "Baseado em 1 avaliação"
                    : `Baseado em ${totalReviews} avaliações`;
        }
    }

    async function initFeaturedTeachers() {
        featuredTeachersGrid.setAttribute("aria-busy", "true");

        try {
            const catalog = await loadAllTeachers();
            const { featured, globalAverage, totalReviews } =
                rankTeachers(catalog);

            renderFeatured(featured);
            updateHeroStats(globalAverage, totalReviews);
        } catch (error) {
            console.error(
                "Falha ao carregar professores em destaque:",
                error
            );
        } finally {
            featuredTeachersGrid.setAttribute("aria-busy", "false");
        }
    }

    initFeaturedTeachers();
}