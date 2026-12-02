package com.unilink.api.service.material;

import com.unilink.api.repository.MaterialShareSearchRepository;
import com.unilink.api.dto.material.request.SendMaterialRequest;
import com.unilink.api.dto.material.response.*;
import com.unilink.api.entity.*;
import com.unilink.api.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class MaterialService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final int MAX_RECIPIENTS = 100;

    private static final Set<LessonStatus> ELIGIBLE_STATUSES =
            EnumSet.of(
                    LessonStatus.CONFIRMED,
                    LessonStatus.COMPLETION_PENDING,
                    LessonStatus.COMPLETED,
                    LessonStatus.DISPUTED
            );

    private final MaterialFileRepository materialFileRepository;
    private final MaterialShareRepository materialShareRepository;
    private final MaterialLessonRepository materialLessonRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final TeacherSubjectRepository teacherSubjectRepository;
    private final MaterialShareSearchRepository materialShareSearchRepository;

    public MaterialService(
            MaterialFileRepository materialFileRepository,
            MaterialShareRepository materialShareRepository,
            MaterialLessonRepository materialLessonRepository,
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            TeacherProfileRepository teacherProfileRepository,
            TeacherSubjectRepository teacherSubjectRepository,
            MaterialShareSearchRepository materialShareSearchRepository
    ) {
        this.materialFileRepository = materialFileRepository;
        this.materialShareRepository = materialShareRepository;
        this.materialLessonRepository = materialLessonRepository;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.teacherProfileRepository = teacherProfileRepository;
        this.teacherSubjectRepository = teacherSubjectRepository;
        this.materialShareSearchRepository = materialShareSearchRepository;
    }

    @Transactional
    public SendMaterialResponse sendMaterial(
            UUID actorId,
            SendMaterialRequest request,
            MultipartFile file
    ) {
        User actor = requireActiveUser(actorId);

        if (request == null || request.teacherSubjectId() == null) {
            throw badRequest("Selecione uma matéria.");
        }

        boolean studentSending = request.teacherId() != null;

        UUID teacherId = studentSending
                ? request.teacherId()
                : actorId;

        TeacherProfile teacher = requireTeacher(teacherId);

        List<UUID> studentIds;

        if (studentSending) {
            requireStudent(actorId);

            if (request.studentIds() != null
                    && !request.studentIds().isEmpty()) {
                throw badRequest(
                        "O aluno não pode selecionar destinatários estudantes."
                );
            }

            if (actorId.equals(teacherId)) {
                throw badRequest(
                        "Não é possível enviar materiais para si mesmo."
                );
            }

            requireActiveUser(teacherId);
            studentIds = List.of(actorId);
        } else {
            studentIds = validateRecipients(request.studentIds());
        }

        TeacherSubject subject = teacherSubjectRepository
                .findById(request.teacherSubjectId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Matéria não encontrada."
                ));

        if (!subject.getTeacherProfile().getId().equals(teacherId)) {
            throw badRequest(
                    "A matéria não pertence ao professor selecionado."
            );
        }

        List<UUID> eligibleIds =
                materialLessonRepository.findEligibleRecipientIds(
                        teacherId,
                        subject.getId(),
                        studentIds,
                        ELIGIBLE_STATUSES
                );

        if (!new HashSet<>(eligibleIds).containsAll(studentIds)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Um ou mais alunos não possuem vínculo válido com o professor nessa matéria."
            );
        }

        Map<UUID, StudentProfile> students =
                studentProfileRepository.findAllById(studentIds)
                        .stream()
                        .collect(Collectors.toMap(
                                StudentProfile::getId,
                                student -> student
                        ));

        if (students.size() != studentIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Um dos perfis de estudante não está mais disponível."
            );
        }

        List<User> studentUsers = userRepository.findAllById(studentIds);

        if (studentUsers.size() != studentIds.size()
                || studentUsers.stream().anyMatch(
                user -> user.getStatus() != UserStatus.ACTIVE
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Um dos estudantes está indisponível para receber materiais."
            );
        }

        MaterialShare replyTo = resolveReply(
                actorId,
                teacherId,
                studentIds,
                subject,
                request.replyToId()
        );

        String note = normalizeNote(request.note());
        ValidatedUpload upload = validateUpload(file);

        MaterialFile materialFile = materialFileRepository.save(
                new MaterialFile(
                        actor,
                        upload.filename(),
                        upload.contentType(),
                        upload.content()
                )
        );

        List<MaterialShare> shares = new ArrayList<>();

        for (UUID studentId : studentIds) {
            shares.add(new MaterialShare(
                    materialFile,
                    teacher,
                    students.get(studentId),
                    subject,
                    subject.getSubject(),
                    actor,
                    note,
                    replyTo
            ));
        }

        List<MaterialShare> saved =
                materialShareRepository.saveAll(shares);

        return new SendMaterialResponse(
                materialFile.getId(),
                saved.stream()
                        .map(MaterialShare::getId)
                        .toList(),
                saved.size()
        );
    }

    @Transactional(readOnly = true)
    public List<MaterialEligibleStudentResponse> getEligibleStudents(
            UUID actorId,
            UUID teacherSubjectId
    ) {
        requireActiveUser(actorId);
        requireTeacher(actorId);

        if (teacherSubjectId == null) {
            throw badRequest("Selecione uma matéria.");
        }

        TeacherSubject subject = teacherSubjectRepository
                .findById(teacherSubjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Matéria não encontrada."
                ));

        if (!subject.getTeacherProfile().getId().equals(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A matéria não pertence ao seu perfil."
            );
        }

        List<MaterialEligibleStudentResponse> results =
                materialLessonRepository.findEligibleStudents(
                        actorId,
                        teacherSubjectId,
                        ELIGIBLE_STATUSES
                );

        Set<UUID> activeIds = userRepository.findAllById(
                        results.stream()
                                .map(MaterialEligibleStudentResponse::studentId)
                                .distinct()
                                .toList()
                )
                .stream()
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .map(User::getId)
                .collect(Collectors.toSet());

        return results.stream()
                .filter(result -> activeIds.contains(result.studentId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MaterialEligibleTeacherResponse> getEligibleTeachers(
            UUID actorId
    ) {
        requireActiveUser(actorId);
        requireStudent(actorId);

        List<MaterialEligibleTeacherResponse> results =
                materialLessonRepository.findEligibleTeachers(
                        actorId,
                        ELIGIBLE_STATUSES
                );

        Set<UUID> activeIds = userRepository.findAllById(
                        results.stream()
                                .map(MaterialEligibleTeacherResponse::teacherId)
                                .distinct()
                                .toList()
                )
                .stream()
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .map(User::getId)
                .collect(Collectors.toSet());

        return results.stream()
                .filter(result -> activeIds.contains(result.teacherId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<MaterialShareResponse> listMaterials(
            UUID actorId,
            UUID teacherId,
            UUID studentId,
            UUID teacherSubjectId,
            String subjectName,
            String filename,
            Boolean sentByMe,
            Instant fromTime,
            Instant toTime,
            int page,
            int size
    ) {
        requireActiveParticipant(actorId);

        if (page < 0 || size < 1 || size > 50) {
            throw badRequest(
                    "A página deve ser positiva ou zero, e o tamanho deve estar entre 1 e 50."
            );
        }

        if (fromTime != null
                && toTime != null
                && fromTime.isAfter(toTime)) {
            throw badRequest(
                    "A data inicial não pode ser posterior à data final."
            );
        }

        String normalizedSubject = normalizeFilter(subjectName);
        String normalizedFilename = normalizeFilter(filename);

        String filenamePattern = normalizedFilename == null
                ? null
                : "%" + normalizedFilename.toLowerCase(Locale.ROOT) + "%";

        return materialShareSearchRepository.searchAccessibleShares(
                actorId,
                teacherId,
                studentId,
                teacherSubjectId,
                normalizedSubject,
                filenamePattern,
                sentByMe,
                fromTime,
                toTime,
                PageRequest.of(page, size)
        );
    }

    @Transactional(readOnly = true)
    public MaterialShareResponse getMaterial(
            UUID actorId,
            UUID shareId
    ) {
        requireActiveParticipant(actorId);

        return materialShareRepository.findAccessibleSummary(
                shareId,
                actorId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Material não encontrado."
        ));
    }

    @Transactional(readOnly = true)
    public MaterialContent getMaterialContent(
            UUID actorId,
            UUID shareId
    ) {
        MaterialShareResponse material = getMaterial(
                actorId,
                shareId
        );

        byte[] content = materialFileRepository.findContentById(
                material.fileId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Arquivo não encontrado."
        ));

        return new MaterialContent(
                content,
                material.originalFilename(),
                material.contentType()
        );
    }

    @Transactional
    public void deleteMaterial(
            UUID actorId,
            UUID shareId
    ) {
        requireActiveParticipant(actorId);

        MaterialShareResponse material =
                materialShareRepository.findAccessibleSummary(
                        shareId,
                        actorId
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Material não encontrado."
                ));

        MaterialFileMetadataResponse metadata =
                materialFileRepository.findMetadataById(
                        material.fileId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Arquivo não encontrado."
                ));

        if (!actorId.equals(metadata.uploadedByUserId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Somente o autor pode excluir o material enviado."
            );
        }

        List<MaterialShare> shares =
                materialShareRepository.findAllByFile_Id(
                        material.fileId()
                );

        materialShareRepository.deleteAll(shares);
        materialShareRepository.flush();
    }

    private MaterialShare resolveReply(
            UUID actorId,
            UUID teacherId,
            List<UUID> studentIds,
            TeacherSubject subject,
            UUID replyToId
    ) {
        if (replyToId == null) {
            return null;
        }

        if (studentIds.size() != 1) {
            throw badRequest(
                    "Uma resposta deve ser direcionada a apenas um aluno."
            );
        }

        MaterialShare original =
                materialShareRepository.findAccessibleEntity(
                        replyToId,
                        actorId
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Material original não encontrado."
                ));

        if (!original.getTeacher().getId().equals(teacherId)
                || !original.getStudent().getId().equals(studentIds.get(0))) {
            throw badRequest(
                    "A resposta deve pertencer à mesma relação entre professor e aluno."
            );
        }

        if (original.getSentBy().getId().equals(actorId)) {
            throw badRequest(
                    "Você só pode responder a um material recebido."
            );
        }

        TeacherSubject originalSubject = original.getTeacherSubject();

        boolean sameSubject = originalSubject != null
                ? originalSubject.getId().equals(subject.getId())
                : original.getSubjectName().equalsIgnoreCase(
                subject.getSubject()
        );

        if (!sameSubject) {
            throw badRequest(
                    "A resposta deve pertencer à mesma matéria."
            );
        }

        return original;
    }

    private List<UUID> validateRecipients(
            List<UUID> studentIds
    ) {
        if (studentIds == null || studentIds.isEmpty()) {
            throw badRequest(
                    "Selecione pelo menos um aluno."
            );
        }

        if (studentIds.size() > MAX_RECIPIENTS) {
            throw badRequest(
                    "Selecione no máximo 100 alunos."
            );
        }

        if (studentIds.stream().anyMatch(Objects::isNull)) {
            throw badRequest(
                    "A lista de alunos contém um identificador inválido."
            );
        }

        if (new HashSet<>(studentIds).size() != studentIds.size()) {
            throw badRequest(
                    "A lista de alunos contém destinatários duplicados."
            );
        }

        return List.copyOf(studentIds);
    }

    private ValidatedUpload validateUpload(
            MultipartFile file
    ) {
        if (file == null || file.isEmpty() || file.getSize() < 1) {
            throw badRequest("Selecione um arquivo válido.");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw badRequest(
                    "O arquivo não pode ultrapassar 10 MB."
            );
        }

        String filename = sanitizeFilename(
                file.getOriginalFilename()
        );

        String extension = filename.toLowerCase(Locale.ROOT);
        String contentType;

        if (extension.endsWith(".pdf")) {
            contentType = "application/pdf";
        } else if (extension.endsWith(".png")) {
            contentType = "image/png";
        } else if (extension.endsWith(".jpg")
                || extension.endsWith(".jpeg")) {
            contentType = "image/jpeg";
        } else if (extension.endsWith(".docx")) {
            contentType =
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        } else if (extension.endsWith(".xlsx")) {
            contentType =
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        } else {
            throw badRequest(
                    "Tipo de arquivo não permitido. Envie PDF, PNG, JPEG, DOCX ou XLSX."
            );
        }

        byte[] content;

        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Não foi possível ler o arquivo.",
                    exception
            );
        }

        if (content.length < 1 || content.length > MAX_FILE_SIZE) {
            throw badRequest(
                    "O tamanho do arquivo é inválido."
            );
        }

        boolean valid = switch (contentType) {
            case "application/pdf" -> hasPrefix(content, 0x25, 0x50, 0x44, 0x46, 0x2D);

            case "image/png" -> hasPrefix(
                    content,
                    0x89, 0x50, 0x4E, 0x47,
                    0x0D, 0x0A, 0x1A, 0x0A
            );

            case "image/jpeg" -> hasPrefix(content, 0xFF, 0xD8, 0xFF);

            case "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ->
                    isOfficeDocument(content, "word/document.xml");

            case "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" ->
                    isOfficeDocument(content, "xl/workbook.xml");

            default -> false;
        };

        if (!valid) {
            throw badRequest(
                    "O conteúdo do arquivo não corresponde ao formato permitido."
            );
        }

        return new ValidatedUpload(
                filename,
                contentType,
                content
        );
    }

    private String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            throw badRequest(
                    "O arquivo precisa possuir um nome válido."
            );
        }

        String normalized = filename.replace('\\', '/');
        normalized = normalized.substring(
                normalized.lastIndexOf('/') + 1
        ).trim();

        if (normalized.isBlank()
                || normalized.length() > 255
                || normalized.chars().anyMatch(Character::isISOControl)) {
            throw badRequest(
                    "O nome do arquivo é inválido."
            );
        }

        return normalized;
    }

    private boolean hasPrefix(
            byte[] content,
            int... signature
    ) {
        if (content.length < signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {
            if ((content[i] & 0xFF) != signature[i]) {
                return false;
            }
        }

        return true;
    }

    private boolean isOfficeDocument(
            byte[] content,
            String requiredEntry
    ) {
        if (!hasPrefix(content, 0x50, 0x4B, 0x03, 0x04)) {
            return false;
        }

        try (ZipInputStream zip = new ZipInputStream(
                new ByteArrayInputStream(content)
        )) {
            boolean hasContentTypes = false;
            boolean hasDocument = false;
            int entryCount = 0;

            ZipEntry entry;

            while ((entry = zip.getNextEntry()) != null) {
                entryCount++;

                if (entryCount > 400) {
                    return false;
                }

                if ("[Content_Types].xml".equals(entry.getName())) {
                    hasContentTypes = true;
                }

                if (requiredEntry.equals(entry.getName())) {
                    hasDocument = true;
                }

                if (hasContentTypes && hasDocument) {
                    return true;
                }
            }

            return false;
        } catch (IOException exception) {
            return false;
        }
    }

    private User requireActiveUser(UUID userId) {
        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário não autenticado."
                ));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        return user;
    }

    private TeacherProfile requireTeacher(UUID teacherId) {
        return teacherProfileRepository.findById(teacherId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Perfil de professor não encontrado."
                ));
    }

    private StudentProfile requireStudent(UUID studentId) {
        return studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Perfil de estudante não encontrado."
                ));
    }

    private void requireActiveParticipant(UUID actorId) {
        requireActiveUser(actorId);

        if (!studentProfileRepository.existsById(actorId)
                && !teacherProfileRepository.existsById(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Esta funcionalidade é exclusiva para estudantes e professores."
            );
        }
    }

    private String normalizeNote(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();

        if (normalized.length() > 1000) {
            throw badRequest(
                    "A observação deve ter no máximo 1000 caracteres."
            );
        }

        return normalized;
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private ResponseStatusException badRequest(
            String message
    ) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    private record ValidatedUpload(
            String filename,
            String contentType,
            byte[] content
    ) {
    }

    public record MaterialContent(
            byte[] content,
            String filename,
            String contentType
    ) {
    }
}
