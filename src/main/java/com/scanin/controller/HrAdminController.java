package com.scanin.controller;

import com.scanin.dto.response.AttendanceReportResponse;
import com.scanin.dto.response.UserResponse;
import com.scanin.dao.entity.OfficeConfig;
import com.scanin.dao.repository.OfficeConfigRepository;
import com.scanin.scheduler.AttendanceScheduler;
import com.scanin.service.AttendanceService;
import com.scanin.service.OfficeIpService;
import com.scanin.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hr")
@RequiredArgsConstructor
@Tag(name = "3. HR və Admin Paneli", description = "Yeni işçilərin yaradılması, günlük giriş-çıxış hesabatları, ofis IP yenilənməsi və Scheduler idarəetməsi (Yalnız HR və ADMIN rolları üçün)")
@SecurityRequirement(name = "bearerAuth")
public class HrAdminController {

    private final UserService userService;
    private final AttendanceService attendanceService;
    private final OfficeIpService officeIpService;
    private final AttendanceScheduler attendanceScheduler;
    private final OfficeConfigRepository officeConfigRepository;

    @Operation(
            summary = "Bütün işçilərin siyahısını əldə etmək",
            description = "Sistemdə qeydiyyatda olan bütün işçiləri, onların EMP kodlarını, vəzifələrini və hesablarını aktivləşdirib-aktivləşdirmədiklərini (username olub-olmadığını) qaytarır."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "İşçilərin siyahısı uğurla gətirildi",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = UserResponse.class)))),
            @ApiResponse(responseCode = "403", description = "Səlahiyyət xətası (Yalnız HR və ya ADMIN)",
                    content = @Content)
    })
    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PostMapping("/1c/request-employees-sync")
    public ResponseEntity<Map<String, Object>> requestEmployeesSync() {
        OfficeConfig config = officeConfigRepository.findById(1L)
                .orElseThrow(() -> new IllegalStateException("Ofis konfiqurasiyası tapılmadı."));
        config.setEmployeeSyncRequested(true);
        officeConfigRepository.save(config);
        return ResponseEntity.ok(Map.of("success", true, "message", "1C sinxronizasiya sorğusu yaradıldı."));
    }

    @Operation(
            summary = "Günlük Davamiyyət (Giriş-Çıxış) Hesabatı",
            description = "Seçilmiş tarix üzrə bütün işçilərin giriş-çıxış saatlarını, gecikmə dəqiqələrini, əlavə iş (overtime) vaxtlarını, ofisə ilk gələni və ən son çıxanı qaytarır. Tarix göndərilməzsə, avtomatik **bu günün** hesabatını qaytarır."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Günlük hesabat siyahısı uğurla gətirildi",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = AttendanceReportResponse.class)))),
            @ApiResponse(responseCode = "403", description = "Səlahiyyət xətası (Yalnız HR və ya ADMIN)",
                    content = @Content)
    })
    @GetMapping("/reports/daily")
    public ResponseEntity<List<AttendanceReportResponse>> getDailyReport(
            @Parameter(description = "Hesabat tarixi (Format: YYYY-MM-DD, məsələn: 2026-10-17). Boş buraxılsa bu gün götürülür.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        return ResponseEntity.ok(attendanceService.getDailyReport(date));
    }

    @GetMapping("/reports/range")
    public ResponseEntity<?> getReportForDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (to.isBefore(from)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Son tarix başlanğıc tarixindən əvvəl ola bilməz."));
        }
        if (ChronoUnit.DAYS.between(from, to) > 365) {
            return ResponseEntity.badRequest().body(Map.of("message", "Bir ixracda ən çox 366 günlük məlumat seçilə bilər."));
        }
        return ResponseEntity.ok(attendanceService.getReportForDateRange(from, to));
    }

    @Operation(
            summary = "Ofisin Dinamik Wi-Fi IP ünvanını yeniləmək",
            description = "Yalnız autentifikasiya olunmuş HR və Admin istifadəçiləri bu endpoint-i çağıra bilər."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Ofis IP ünvanı uğurla yeniləndi"),
            @ApiResponse(responseCode = "403", description = "HR və ya Admin rolu tələb olunur")
    })
    @PostMapping("/office-ip/update")
    public ResponseEntity<Map<String, String>> updateOfficeIp(
            HttpServletRequest request,
            org.springframework.security.core.Authentication authentication) {

        String newIp = officeIpService.updateDynamicOfficeIp(request, authentication.getName());
        return ResponseEntity.ok(Map.of(
                "message", "✅ Ofisin yeni Wi-Fi IP ünvanı uğurla yadda saxlanıldı!",
                "currentOfficeIp", newIp
        ));
    }

    @Operation(
            summary = "Çıxışı unudan işçiləri bağlayan Scheduler-i əllə işə salmaq (Test üçün)",
            description = "Normalda hər gecə saat 23:59-da avtomatik işləyən metodu gecəni gözləmədən dərhal test etmək üçün istifadə olunur. Açıq qalmış (`WORKING`) qeydləri `FORGOT_CHECKOUT` statusuna keçirir."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Açıq qalmış iş günləri avtomatik bağlandı"),
            @ApiResponse(responseCode = "403", description = "Səlahiyyət xətası (Yalnız HR və ya ADMIN)")
    })
    @PostMapping("/scheduler/trigger-auto-close")
    public ResponseEntity<Map<String, String>> triggerAutoCloseManually() {
        attendanceScheduler.autoCloseForgottenCheckouts();
        return ResponseEntity.ok(Map.of(
                "message", "🕚 Çıxışı unudan işçilərin günü avtomatik bağlandı (FORGOT_CHECKOUT)!"
        ));
    }
}
