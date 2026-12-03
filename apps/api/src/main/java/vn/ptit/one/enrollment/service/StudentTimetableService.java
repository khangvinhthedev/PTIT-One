package vn.ptit.one.enrollment.service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import vn.ptit.one.auth.model.AuthenticatedUser;
import vn.ptit.one.auth.model.Role;
import vn.ptit.one.enrollment.repository.CrossSiteRepository;
import vn.ptit.one.enrollment.repository.EnrollmentRepository;
import vn.ptit.one.shared.exception.ApiException;
import vn.ptit.one.shared.routing.SiteContext;
import vn.ptit.one.timetable.model.Timetable;
import vn.ptit.one.timetable.model.TimetableEntry;
import vn.ptit.one.timetable.service.ScheduleService;

/**
 * Thời khoá biểu của sinh viên (F09).
 *
 * <p>Nằm ở {@code enrollment} chứ không ở {@code timetable}: lịch của sinh viên
 * là lịch của các lớp họ đang ghi danh. F08 cũng cần {@code enrollment → timetable}
 * để kiểm trùng lịch, nên đặt ở đây giữ phụ thuộc một chiều.
 */
@Service
@Profile("central")
public class StudentTimetableService {

    private static final Comparator<TimetableEntry> THEO_GIO = Comparator.comparingInt(TimetableEntry::thu)
            .thenComparingInt(TimetableEntry::tietBatDau).thenComparing(TimetableEntry::maLopHP);

    private final EnrollmentRepository enrollments;
    private final CrossSiteRepository crossSite;
    private final ScheduleService schedules;

    public StudentTimetableService(EnrollmentRepository enrollments, CrossSiteRepository crossSite,
            ScheduleService schedules) {
        this.enrollments = enrollments;
        this.crossSite = crossSite;
        this.schedules = schedules;
    }

    public Timetable timetable(AuthenticatedUser user, String maHocKy, Integer tuan) {
        if (user.role() != Role.SINH_VIEN || user.entityId() == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "AUTH_FORBIDDEN",
                    "Chỉ sinh viên mới có thời khoá biểu học tập.");
        }
        Timetable tai = schedules.timetable(maHocKy, enrollments.activeClasses(user.entityId(), maHocKy), tuan);
        // Phần 1 (explicit() null) không có bảng mirror. Lớp liên cơ sở không có LichHoc
        // ở đây nên "tai" chưa có nó — gộp không bị đếm hai lần.
        if (SiteContext.explicit() == null) {
            return tai;
        }
        List<TimetableEntry> buoiHoc = Stream.concat(tai.buoiHoc().stream(),
                crossSite.mirrorEntries(user.entityId(), maHocKy).stream()
                        .filter(buoi -> tuan == null || buoi.coTrongTuan(tuan)))
                .sorted(THEO_GIO).toList();
        return new Timetable(tai.maHocKy(), tai.ngayBatDau(), tai.tuan(), buoiHoc);
    }
}
