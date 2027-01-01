package kr.mashup.branding.facade;

import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.domain.member.Platform;
import kr.mashup.branding.domain.schedule.Schedule;
import kr.mashup.branding.domain.schedule.ScheduleStatus;
import kr.mashup.branding.facade.attendance.AttendanceFacadeService;
import kr.mashup.branding.facade.danggn.DanggnFacadeService;
import kr.mashup.branding.service.danggn.DanggnScoreService;
import kr.mashup.branding.service.member.MemberService;
import kr.mashup.branding.service.schedule.ScheduleService;
import kr.mashup.branding.ui.attendance.response.TotalAttendanceResponse;
import kr.mashup.branding.ui.danggn.response.DanggnPlatformRankResponse;
import kr.mashup.branding.util.DateRange;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MemberPlatformCompatibilityTest {
    private static final List<Platform> LEGACY_PLATFORMS = List.of(
        Platform.SPRING, Platform.NODE, Platform.IOS, Platform.ANDROID, Platform.WEB, Platform.DESIGN);

    @Mock private MemberService members;
    @Mock private ScheduleService schedules;
    @Mock private DanggnScoreService scores;
    @InjectMocks private AttendanceFacadeService attendance;
    @InjectMocks private DanggnFacadeService danggn;

    @Test
    void attendanceOnlyExposesExistingMemberPlatforms() {
        LocalDate today = LocalDate.now();
        Generation generation = Generation.of(16, DateRange.of(today, today));
        Schedule schedule = mock(Schedule.class);
        when(schedules.getByIdAndStatusOrThrow(1L, ScheduleStatus.PUBLIC)).thenReturn(schedule);
        when(schedule.getGeneration()).thenReturn(generation);

        assertThat(attendance.getTotalAttendance(1L).getPlatformInfos())
            .extracting(TotalAttendanceResponse.PlatformInfo::getPlatform)
            .containsExactlyInAnyOrderElementsOf(LEGACY_PLATFORMS);
        verify(members, times(6)).getAllByPlatformAndGeneration(any(), eq(generation));
    }

    @Test
    void emptyRankingDoesNotAddRecruitingOnlyTeams() {
        when(scores.getDanggnScorePlatformOrderedList(16, 1L)).thenReturn(List.of());

        assertThat(danggn.getPlatformRankList(16, 1L))
            .extracting(DanggnPlatformRankResponse::getPlatform)
            .containsExactlyInAnyOrderElementsOf(LEGACY_PLATFORMS);
    }
}
