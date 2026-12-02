package com.unilink.api.controller.material;

import com.unilink.api.dto.material.request.SendMaterialRequest;
import com.unilink.api.dto.material.response.*;
import com.unilink.api.security.SessionUserResolver;
import com.unilink.api.service.material.MaterialService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/materials")
public class MaterialController {

    private final MaterialService materialService;

    public MaterialController(MaterialService materialService) {
        this.materialService = materialService;
    }

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<SendMaterialResponse> sendMaterial(
            @Valid @RequestPart("metadata") SendMaterialRequest metadata,
            @RequestPart("file") MultipartFile file,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        SendMaterialResponse response = materialService.sendMaterial(
                actorId,
                metadata,
                file
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/eligible-students")
    public ResponseEntity<List<MaterialEligibleStudentResponse>>
    getEligibleStudents(
            @RequestParam UUID teacherSubjectId,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        return ResponseEntity.ok(
                materialService.getEligibleStudents(
                        actorId,
                        teacherSubjectId
                )
        );
    }

    @GetMapping("/eligible-teachers")
    public ResponseEntity<List<MaterialEligibleTeacherResponse>>
    getEligibleTeachers(
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        return ResponseEntity.ok(
                materialService.getEligibleTeachers(actorId)
        );
    }

    @GetMapping
    public ResponseEntity<Page<MaterialShareResponse>> listMaterials(
            @RequestParam(required = false) UUID teacherId,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(required = false) UUID teacherSubjectId,
            @RequestParam(required = false) String subjectName,
            @RequestParam(required = false) String filename,
            @RequestParam(required = false) Boolean sentByMe,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant fromTime,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant toTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        Page<MaterialShareResponse> response =
                materialService.listMaterials(
                        actorId,
                        teacherId,
                        studentId,
                        teacherSubjectId,
                        subjectName,
                        filename,
                        sentByMe,
                        fromTime,
                        toTime,
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MaterialShareResponse> getMaterial(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        MaterialShareResponse response =
                materialService.getMaterial(actorId, id);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/content")
    public ResponseEntity<byte[]> getMaterialContent(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean download,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        MaterialService.MaterialContent material =
                materialService.getMaterialContent(
                        actorId,
                        id
                );

        boolean previewAllowed =
                material.contentType().equals("application/pdf")
                        || material.contentType().equals("image/png")
                        || material.contentType().equals("image/jpeg");

        String dispositionType =
                !download && previewAllowed
                        ? "inline"
                        : "attachment";

        ContentDisposition disposition =
                ContentDisposition.builder(dispositionType)
                        .filename(
                                material.filename(),
                                StandardCharsets.UTF_8
                        )
                        .build();

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                material.contentType()
                        )
                )
                .contentLength(material.content().length)
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )
                .body(material.content());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMaterial(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        materialService.deleteMaterial(
                actorId,
                id
        );

        return ResponseEntity.noContent().build();
    }
}
