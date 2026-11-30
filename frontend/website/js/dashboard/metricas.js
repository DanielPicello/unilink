const metricasAulasMes = document.getElementById("metricasAulasMes");
const metricasAulasDelta = document.getElementById("metricasAulasDelta");
const metricasHoras = document.getElementById("metricasHoras");
const metricasHorasDelta = document.getElementById("metricasHorasDelta");
const metricasSidebar = document.getElementById("panelSidebar");
const metricasProfessor = metricasSidebar?.dataset.panel === "professor";

function metricasHorasTexto(value) {
    const minutos = Math.round(Number(value || 0) * 60);
    return formatLessonDuration(minutos) || "0min";
}

function metricasErro() {
    if (metricasAulasMes) metricasAulasMes.textContent = "—";
    if (metricasAulasDelta) metricasAulasDelta.textContent = "Indisponível";
    if (metricasHoras) metricasHoras.textContent = "—";
    if (metricasHorasDelta) metricasHorasDelta.textContent = "Indisponível";
}

async function carregarMetricas() {
    if (!metricasAulasMes && !metricasHoras) return;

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
    } catch (error) {
        console.error("Falha ao carregar métricas:", error);
        metricasErro();
    }
}

document.addEventListener("DOMContentLoaded", carregarMetricas);