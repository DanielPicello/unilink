package com.unilink.api.service.rating;

import com.unilink.api.dto.rating.response.TeacherRatingResponse;
import com.unilink.api.dto.rating.response.TeacherRatingSummaryResponse;
import com.unilink.api.entity.Lesson;
import com.unilink.api.entity.LessonStatus;
import com.unilink.api.entity.UserStatus;
import com.unilink.api.entity.TeacherProfile;
import com.unilink.api.entity.TeacherRating;
import com.unilink.api.entity.User;
import com.unilink.api.repository.LessonRepository;
import com.unilink.api.repository.TeacherProfileRepository;
import com.unilink.api.repository.TeacherRatingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class TeacherRatingService {

    private static final BigDecimal MIN_RATING =
            new BigDecimal("1.0");

    private static final BigDecimal MAX_RATING =
            new BigDecimal("5.0");

    private static final BigDecimal RATING_STEP =
            new BigDecimal("0.5");

    private final TeacherRatingRepository teacherRatingRepository;
    private final LessonRepository lessonRepository;
    private final TeacherProfileRepository teacherProfileRepository;

    public TeacherRatingService(
            TeacherRatingRepository teacherRatingRepository,
            LessonRepository lessonRepository,
            TeacherProfileRepository teacherProfileRepository
    ) {
        this.teacherRatingRepository = teacherRatingRepository;
        this.lessonRepository = lessonRepository;
        this.teacherProfileRepository = teacherProfileRepository;
    }

    @Transactional
    public UUID createRating(
            UUID actorId,
            UUID lessonId,
            BigDecimal rating
    ) {

        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        if (lessonId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a aula."
            );
        }

        if (rating == null
                || rating.compareTo(MIN_RATING) < 0
                || rating.compareTo(MAX_RATING) > 0
                || rating.remainder(RATING_STEP)
                .compareTo(BigDecimal.ZERO) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A avaliação deve ser de 1 a 5, em intervalos de 0.5."
            );
        }

        Lesson lesson = lessonRepository
                .findByIdForUpdate(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        User student = lesson.getStudent();

        if (!student.getId().equals(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Somente o aluno desta aula pode avaliar o professor."
            );
        }

        if (student.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        if (lesson.getStatus() != LessonStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Somente aulas concluídas podem ser avaliadas."
            );
        }

        if (teacherRatingRepository.existsByLesson_Id(lessonId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta aula já foi avaliada."
            );
        }

        TeacherRating teacherRating = new TeacherRating(
                lesson,
                rating
        );

        teacherRatingRepository.save(teacherRating);

        return teacherRating.getId();
    }

    @Transactional(readOnly = true)
    public TeacherRatingResponse getRatingByLesson(
            UUID actorId,
            UUID lessonId
    ) {

        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        if (lessonId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a aula."
            );
        }

        Lesson lesson = lessonRepository
                .findById(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        boolean isStudent = actorId.equals(
                lesson.getStudent().getId()
        );

        boolean isTeacher = actorId.equals(
                lesson.getTeacher().getId()
        );

        if (!isStudent && !isTeacher) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não participa desta aula."
            );
        }

        User actor = isStudent
                ? lesson.getStudent()
                : lesson.getTeacher();

        if (actor.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        TeacherRating teacherRating = teacherRatingRepository
                .findByLesson_Id(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Avaliação não encontrada."
                ));

        return new TeacherRatingResponse(
                teacherRating.getId(),
                lesson.getId(),
                teacherRating.getRating(),
                teacherRating.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public TeacherRatingSummaryResponse getTeacherRatingSummary(
            UUID teacherId
    ) {

        if (teacherId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe o professor."
            );
        }

        TeacherProfile teacherProfile = teacherProfileRepository
                .findById(teacherId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Professor não encontrado."
                ));

        if (!teacherProfile.isPublic()
                || teacherProfile.getUser().getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Professor não encontrado."
            );
        }

        long totalRatings = teacherRatingRepository
                .countByLesson_Teacher_Id(teacherId);

        if (totalRatings == 0) {
            return new TeacherRatingSummaryResponse(
                    teacherId,
                    null,
                    0
            );
        }

        BigDecimal sum = teacherRatingRepository
                .sumRatingsByTeacherId(teacherId);

        BigDecimal average = sum.divide(
                BigDecimal.valueOf(totalRatings),
                2,
                RoundingMode.HALF_UP
        );

        return new TeacherRatingSummaryResponse(
                teacherId,
                average,
                totalRatings
        );
    }
}
