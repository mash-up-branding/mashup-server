package kr.mashup.branding.facade.application;

import kr.mashup.branding.domain.adminmember.entity.AdminMember;
import kr.mashup.branding.domain.adminmember.entity.Position;
import kr.mashup.branding.domain.applicant.Applicant;
import kr.mashup.branding.domain.application.Application;
import kr.mashup.branding.domain.application.ApplicationStatus;
import kr.mashup.branding.domain.application.form.ApplicationForm;
import kr.mashup.branding.domain.exception.UnauthorizedException;
import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.domain.team.CreateTeamVo;
import kr.mashup.branding.domain.team.Team;
import kr.mashup.branding.service.adminmember.AdminMemberService;
import kr.mashup.branding.service.application.ApplicationService;
import kr.mashup.branding.service.generation.GenerationService;
import kr.mashup.branding.service.team.TeamService;
import kr.mashup.branding.util.DateRange;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminApplicationExcelFacadeServiceTest {
    @Mock private AdminMemberService admins;
    @Mock private ApplicationService applications;
    @Mock private GenerationService generations;
    @Mock private TeamService teams;
    @InjectMocks private AdminApplicationExcelFacadeService service;

    private Team setupTeam(Position position, int number, String name) {
        AdminMember admin = AdminMember.of("admin", "", position);
        ReflectionTestUtils.setField(admin, "adminMemberId", 1L);
        when(admins.getByAdminMemberId(1L)).thenReturn(admin);
        LocalDate today = LocalDate.now();
        Generation generation = Generation.of(number, DateRange.of(today, today));
        Team team = Team.of(CreateTeamVo.of(generation, name));
        ReflectionTestUtils.setField(team, "teamId", 42L);
        return team;
    }

    @ParameterizedTest
    @CsvSource({"MASHUP_LEADER,16,Spring", "MASHUP_LEADER,17,Server", "SERVER_LEADER,17,Server",
        "NODE_LEADER,16,Node"})
    void exportsAuthorizedTeam(Position position, int number, String name) {
        Team team = setupTeam(position, number, name);
        Generation generation = team.getGeneration();
        when(generations.getLatestGeneration()).thenReturn(generation);
        when(teams.findAllTeamsByGeneration(generation)).thenReturn(List.of(team));
        Application application = Application.of(Applicant.of("test@example.com", "id"), ApplicationForm.of(team, name));
        ReflectionTestUtils.setField(application, "status", ApplicationStatus.SUBMITTED);
        when(applications.getApplications(eq(1L), eq(generation), argThat(query -> query.getTeamId().equals(42L))))
            .thenReturn(new PageImpl<>(List.of(application)));

        assertThat(service.generateCsv(1L, null).contentLength()).isPositive();
    }

    @Test
    void exportsSelectedPreviousTeamInsteadOfLatestGeneration() {
        Team spring = setupTeam(Position.MASHUP_LEADER, 16, "Spring");
        LocalDate today = LocalDate.now();
        Generation latest = Generation.of(17, DateRange.of(today.plusDays(1), today.plusDays(90)));
        // 최신 기수가 17기여도 지정한 16기 팀으로 내보내는지 확인
        lenient().when(generations.getLatestGeneration()).thenReturn(latest);
        when(teams.getTeam(42L)).thenReturn(spring);
        Applicant applicant = Applicant.of("spring16@example.com", "spring16");
        applicant.update("16기 지원자", "010-0000-0000", LocalDate.of(2000, 1, 1), "소속 학교", "서울");
        Application application = Application.of(applicant, ApplicationForm.of(spring, "16기 Spring 지원서"));
        ReflectionTestUtils.setField(application, "status", ApplicationStatus.SUBMITTED);
        when(applications.getApplications(eq(1L), eq(spring.getGeneration()),
                argThat(query -> Long.valueOf(42L).equals(query.getTeamId()))))
            .thenReturn(new PageImpl<>(List.of(application)));

        String csv = new String(service.generateCsv(1L, 42L).getByteArray(), StandardCharsets.UTF_8);

        assertThat(csv).isEqualTo("\uFEFF이름,소속,거주지\n16기 지원자,소속 학교,서울\n");
        verify(teams).getTeam(42L);
        verify(applications).getApplications(eq(1L), eq(spring.getGeneration()),
            argThat(query -> Long.valueOf(42L).equals(query.getTeamId())));
        verify(generations, never()).getLatestGeneration();
    }

    @Test
    void serverReviewerCannotExportPreviousSpringApplications() {
        Team team = setupTeam(Position.SERVER_LEADER, 16, "Spring");
        when(teams.getTeam(42L)).thenReturn(team);

        assertThatThrownBy(() -> service.generateCsv(1L, 42L)).isInstanceOf(UnauthorizedException.class);
        verifyNoInteractions(applications);
    }
}
