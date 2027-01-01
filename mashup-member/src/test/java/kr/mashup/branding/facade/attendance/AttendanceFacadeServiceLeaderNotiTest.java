package kr.mashup.branding.facade.attendance;

import kr.mashup.branding.domain.adminmember.entity.AdminMember;
import kr.mashup.branding.domain.adminmember.entity.Position;
import kr.mashup.branding.domain.attendance.AttendanceCode;
import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.domain.member.Member;
import kr.mashup.branding.domain.member.Platform;
import kr.mashup.branding.domain.pushnoti.vo.PushNotiSendVo;
import kr.mashup.branding.domain.schedule.Event;
import kr.mashup.branding.domain.schedule.Schedule;
import kr.mashup.branding.domain.schedule.ScheduleType;
import kr.mashup.branding.domain.storage.Storage;
import kr.mashup.branding.infrastructure.pushnoti.PushNotiEventPublisher;
import kr.mashup.branding.service.adminmember.AdminMemberService;
import kr.mashup.branding.service.attendance.AttendanceCodeService;
import kr.mashup.branding.service.attendance.AttendanceService;
import kr.mashup.branding.service.member.MemberService;
import kr.mashup.branding.service.schedule.ScheduleService;
import kr.mashup.branding.service.storage.StorageService;
import kr.mashup.branding.util.DateRange;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceFacadeServiceLeaderNotiTest {

    @Mock
    private AttendanceService attendanceService;
    @Mock
    private MemberService memberService;
    @Mock
    private ScheduleService scheduleService;
    @Mock
    private AttendanceCodeService attendanceCodeService;
    @Mock
    private PushNotiEventPublisher pushNotiEventPublisher;
    @Mock
    private AdminMemberService adminMemberService;
    @Mock
    private StorageService storageService;

    @InjectMocks
    private AttendanceFacadeService sut;

    @Test
    @DisplayName("Storage에 키가 없어도 스케줄러가 예외 없이 동작한다 (기본값 3분 사용)")
    void sendAttendanceLatePushNoti_worksWithoutStorageKey() {
        // given
        when(storageService.findByKeyOptional("leader-noti-before-minutes"))
                .thenReturn(Optional.empty());
        when(attendanceCodeService.findAllByEndedAtLeftOpenBetween(any(), any()))
                .thenReturn(Collections.emptyList());

        // when - 예외 없이 정상 실행되어야 함
        sut.sendAttendanceLatePushNotiToLeaders();

        // then
        verify(storageService).findByKeyOptional("leader-noti-before-minutes");
        verify(attendanceCodeService).findAllByEndedAtLeftOpenBetween(any(), any());
    }

    @Test
    @DisplayName("Storage에 키가 있으면 해당 값을 사용한다")
    void sendAttendanceLatePushNoti_usesStorageValue() {
        // given
        Storage storage = Storage.of("leader-noti-before-minutes", Map.of("value", 5));
        when(storageService.findByKeyOptional("leader-noti-before-minutes"))
                .thenReturn(Optional.of(storage));
        when(attendanceCodeService.findAllByEndedAtLeftOpenBetween(any(), any()))
                .thenReturn(Collections.emptyList());

        // when
        sut.sendAttendanceLatePushNotiToLeaders();

        // then
        verify(storageService).findByKeyOptional("leader-noti-before-minutes");
    }

    @Test
    @DisplayName("AttendanceCode가 없으면 푸시를 발송하지 않는다")
    void sendAttendanceLatePushNoti_noPushWhenNoAttendanceCode() {
        // given
        when(storageService.findByKeyOptional(any())).thenReturn(Optional.empty());
        when(attendanceCodeService.findAllByEndedAtLeftOpenBetween(any(), any()))
                .thenReturn(Collections.emptyList());

        // when
        sut.sendAttendanceLatePushNotiToLeaders();

        // then
        verify(pushNotiEventPublisher, never()).publishPushNotiSendEvent(any());
        verify(pushNotiEventPublisher, never()).publishDiscordEvent(any());
    }

    private List<Member> setupLeaders() {
        List<AdminMember> admins = new ArrayList<>();
        List<Member> members = new ArrayList<>();
        for (Position position : List.of(Position.SPRING_LEADER, Position.NODE_SUBLEADER,
                Position.MASHUP_LEADER, Position.BRANDING_SUBLEADER, Position.SERVER_LEADER,
                Position.SERVER_SUBLEADER)) {
            long id = admins.size() + 1L;
            AdminMember admin = mock(AdminMember.class);
            when(admin.getPosition()).thenReturn(position);
            when(admin.getMemberId()).thenReturn(id);
            admins.add(admin);
            Member member = mock(Member.class, position.name());
            when(member.getId()).thenReturn(id);
            members.add(member);
        }
        when(adminMemberService.getLeadersWithMemberId()).thenReturn(admins);
        when(memberService.findAllByIds(any())).thenReturn(members);
        return members;
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("17기 Server 심사 직책이 있어도 16기 출석·지각 마감 알림은 기존 담당자에게만 간다")
    void preservesAttendanceRecipients(boolean late) {
        List<Member> leaders = setupLeaders();
        LocalDate today = LocalDate.now();
        Generation generation = Generation.of(16, DateRange.of(today, today));
        AttendanceCode code = mock(AttendanceCode.class);
        Event event = mock(Event.class);
        Schedule schedule = mock(Schedule.class);
        when(code.getEvent()).thenReturn(event);
        when(event.getSchedule()).thenReturn(schedule);
        when(schedule.getScheduleType()).thenReturn(ScheduleType.ALL);
        when(schedule.getGeneration()).thenReturn(generation);
        when(schedule.checkAvailabilityByPlatform(any())).thenReturn(true);
        for (Platform platform : Platform.values()) {
            Member absent = mock(Member.class);
            when(absent.getName()).thenReturn(platform.name());
            when(memberService.getAllByPlatformAndGeneration(platform, generation)).thenReturn(List.of(absent));
        }

        if (late) {
            when(attendanceCodeService.findAllByEndedAtLeftOpenBetween(any(), any())).thenReturn(List.of(code));
            sut.sendAttendanceLatePushNotiToLeaders();
        } else {
            when(attendanceCodeService.findAllByLatenessEndedAtLeftOpenBetween(any(), any())).thenReturn(List.of(code));
            sut.sendAttendanceAbsentPushNotiToLeaders();
        }

        ArgumentCaptor<PushNotiSendVo> pushes = ArgumentCaptor.forClass(PushNotiSendVo.class);
        verify(pushNotiEventPublisher, times(6)).publishPushNotiSendEvent(pushes.capture());
        for (PushNotiSendVo push : pushes.getAllValues()) {
            List<Member> expected = new ArrayList<>(leaders.subList(2, 4));
            if (push.getBody().startsWith("Spring")) expected.add(leaders.get(0));
            if (push.getBody().startsWith("Node")) expected.add(leaders.get(1));
            assertThat(push.getMembers()).containsExactlyInAnyOrderElementsOf(expected);
        }
    }

    @Test
    @DisplayName("오프라인 명찰 알림은 기존 리더에게 한 번씩만 발송한다")
    void preservesBadgeRecipients() {
        List<Member> leaders = setupLeaders();
        Storage hour = Storage.of("seminar-reminder-hour", Map.of("value", LocalDateTime.now().getHour()));
        when(storageService.findByKeyOptional("seminar-reminder-hour")).thenReturn(Optional.of(hour));
        Schedule schedule = mock(Schedule.class);
        when(schedule.isOnline()).thenReturn(false);
        when(scheduleService.getTodayPublicAllSchedules(any())).thenReturn(List.of(schedule));

        sut.sendSeminarBadgeReminderToLeaders();

        ArgumentCaptor<PushNotiSendVo> push = ArgumentCaptor.forClass(PushNotiSendVo.class);
        verify(pushNotiEventPublisher).publishPushNotiSendEvent(push.capture());
        assertThat(push.getValue().getMembers()).containsExactlyInAnyOrderElementsOf(leaders.subList(0, 4));
    }
}
