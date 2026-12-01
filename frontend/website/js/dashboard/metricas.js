const metricasAulasMes = document.getElementById("metricasAulasMes");
const metricasAulasDelta = document.getElementById("metricasAulasDelta");
const metricasHoras = document.getElementById("metricasHoras");
const metricasHorasDelta = document.getElementById("metricasHorasDelta");
const metricasSidebar = document.getElementById("panelSidebar");
const metricasProfessor = metricasSidebar?.dataset.panel === "professor";
const metricasAvaliacao = document.getElementById("metricasAvaliacao");
const metricasAvaliacoesDelta = document.getElementById("metricasAvaliacoesDelta");
const metricasAvaliacoesDadas = document.getElementById("metricasAvaliacoesDadas");
const metricasAvaliacoesDadasDelta = document.getElementById("metricasAvaliacoesDadasDelta");

function metricasHorasTexto(value) {
    const minutos = Math.round(Number(value || 0) * 60);
    return formatLessonDuration(minutos) || "0min";
}

function metricasErro() {
    if (metricasAulasMes) metricasAulasMes.textContent = "—";
    if (metricasAulasDelta) metricasAulasDelta.textContent = "Indisponível";
    if (metricasHoras) metricasHoras.textContent = "—";
    if (metricasHorasDelta) metricasHorasDelta.textContent = "Indisponível";
    if (metricasAvaliacao) metricasAvaliacao.textContent = "—";
    if (metricasAvaliacoesDelta) metricasAvaliacoesDelta.textContent = "Indisponível";
    if (metricasAvaliacoesDadas) metricasAvaliacoesDadas.textContent = "—";
    if (metricasAvaliacoesDadasDelta) metricasAvaliacoesDadasDelta.textContent = "Indisponível";
}

async function carregarAvaliacoesDadas() {
    if (!metricasAvaliacoesDadas) return;

    try {
        const data = await listStudentLessons({
            status: "COMPLETED",
            page: 0,
            size: 50,
        });

        const meta = lessonPageMeta(data);
        const lessons = meta.content;

        const ratings = await Promise.all(
            lessons.map((lesson) =>
                getLessonRatingOrNull(lesson.id).catch(() => null)
            )
        );

        const total = ratings.filter(Boolean).length;
        const parcial = Number(meta.totalElements ?? 0) > lessons.length;

        metricasAvaliacoesDadas.textContent = parcial
            ? `${total}+`
            : String(total);

        if (metricasAvaliacoesDadasDelta) {
            metricasAvaliacoesDadasDelta.textContent = total
                ? `${total} enviada${total === 1 ? "" : "s"}`
                : "Nenhuma enviada";
        }
    } catch (error) {
        metricasAvaliacoesDadas.textContent = "—";
        if (metricasAvaliacoesDadasDelta) {
            metricasAvaliacoesDadasDelta.textContent = "Indisponível";
        }
    }
}

async function carregarMetricas() {
    if (!metricasAulasMes && !metricasHoras && !metricasAvaliacao && !metricasAvaliacoesDadas) return;

    try {
        if (metricasProfessor) {
            const data = await getTeacherLessonMetrics();

            if (metricasAulasMes) {
                metricasAulasMes.textContent = String(data?.lessonsThisMonth ?? 0);
            }

            if (metricasAulasDelta) {
                metricasAulasDelta.textContent =
                    `${metricasHorasTexto(data?.totalCompletedHours)} concluídas`;
            }

            let average = data?.averageRating ?? null;
            let total = null;

            try {
                const user = await getCurrentUser();
                const summary = await getTeacherRatingSummary(user.id);

                average = summary?.averageRating ?? average;
                total = Number(summary?.totalRatings ?? 0);
            } catch (error) {
            }

            if (metricasAvaliacao) {
                metricasAvaliacao.textContent = ratingText(average) ?? "—";
            }

            if (metricasAvaliacoesDelta) {
                if (total !== null && total > 0) {
                    metricasAvaliacoesDelta.textContent =
                        `${total} ${total === 1 ? "avaliação" : "avaliações"}`;
                } else if (ratingText(average)) {
                    metricasAvaliacoesDelta.textContent = "Média das avaliações";
                } else {
                    metricasAvaliacoesDelta.textContent = "Sem avaliações";
                }
            }
            return;
        }

        const data = await getStudentLessonMetrics();

        if (metricasAulasMes) {
            metricasAulasMes.textContent = String(data?.lessonsThisMonth ?? 0);
        }

        if (metricasAulasDelta) {
            const proximas = Number(data?.upcomingLessons ?? 0);
            metricasAulasDelta.textContent = proximas
                ? `${proximas} aula(s) confirmada(s)`
                : "Nenhuma aula futura";
        }

        if (metricasHoras) {
            metricasHoras.textContent = metricasHorasTexto(data?.totalCompletedHours);
        }

        if (metricasHorasDelta) {
            metricasHorasDelta.textContent =
                `${formatLessonMoney(data?.completedLessonsValue)} em aulas concluídas`;
        }
        await carregarAvaliacoesDadas();
    } catch (error) {
        console.error("Falha ao carregar métricas:", error);
        metricasErro();
    }
}

document.addEventListener("DOMContentLoaded", carregarMetricas);
document.addEventListener("lessons:refresh", carregarMetricas);