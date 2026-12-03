package vn.ptit.one.enrollment.service;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import vn.ptit.one.auth.model.AuthenticatedUser;
import vn.ptit.one.auth.model.Role;
import vn.ptit.one.course.model.ClassSection;
import vn.ptit.one.course.service.ClassSectionService;
import vn.ptit.one.shared.exception.ApiException;
import vn.ptit.one.shared.routing.SiteProperties;
import vn.ptit.one.timetable.service.ScheduleService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Danh sách lớp liên cơ sở: chỉ đúng lớp Host sẽ nhận, và chỉ ở cơ sở có thật. */
class CrossCampusClassesTest {

    private static final AuthenticatedUser SV_HCM = new AuthenticatedUser(
            "n21dccn001", Role.SINH_VIEN, "N21DCCN001", "HCM", UUID.randomUUID(), 1, Instant.MAX);

    @Test
    void chiHienLopMoTrucTuyenChoPhepLienCoSo() {
        ClassSectionService classes = mock(ClassSectionService.class);
        when(classes.searchAtCurrentSite("2026-1")).thenReturn(List.of(
                lop("OK", "MO", true, "TRUC_TUYEN"),
                lop("DONG", "DONG", true, "TRUC_TUYEN"),
                lop("KHONG_CHO", "MO", false, "TRUC_TUYEN"),
                lop("TRUC_TIEP", "MO", false, "TRUC_TIEP")));
        CrossSiteHostService host = new CrossSiteHostService(null, classes, null, null, Clock.systemUTC());

        assertThat(host.openForCrossCampus("2026-1")).extracting(ClassSection::maLopHP).containsExactly("OK");
    }

    @Test
    void maCoSoLaHoacCoSoNhaBiChan404() {
        Map<String, SiteProperties.Node> nodes = new LinkedHashMap<>();
        nodes.put("HCM", new SiteProperties.Node("jdbc:x", "u", "p"));
        nodes.put("HN", new SiteProperties.Node("jdbc:x", "u", "p"));
        nodes.put("DN", new SiteProperties.Node("", "u", "p")); // chưa khai url → không có pool
        CrossSiteEnrollmentService svc = new CrossSiteEnrollmentService(
                null, null, mock(ScheduleService.class), new SiteProperties(null, nodes, 5));

        assertThatCode(() -> svc.requireOtherCampus(SV_HCM, "HN")).doesNotThrowAnyException();
        for (String sai : List.of("XYZ", "hn", "HCM", "DN", "MASTER")) {
            assertThatThrownBy(() -> svc.requireOtherCampus(SV_HCM, sai))
                    .as(sai).isInstanceOf(ApiException.class).hasMessageContaining(sai);
        }
    }

    private static ClassSection lop(String ma, String trangThai, boolean lienCoSo, String hinhThuc) {
        return new ClassSection(ma, "INT1", "Mon", 3, "2026-1", "HN", null, null, 40, 0,
                trangThai, lienCoSo, hinhThuc, 1);
    }
}
