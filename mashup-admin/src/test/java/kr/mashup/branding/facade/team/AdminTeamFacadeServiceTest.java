package kr.mashup.branding.facade.team;

import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.domain.team.CreateTeamVo;
import kr.mashup.branding.domain.team.Team;
import kr.mashup.branding.service.generation.GenerationService;
import kr.mashup.branding.service.team.TeamService;
import kr.mashup.branding.ui.team.AdminTeamController;
import kr.mashup.branding.ui.team.vo.TeamResponse;
import kr.mashup.branding.util.DateRange;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AdminTeamFacadeServiceTest {
    @Test
    void defaultsToLatestGenerationAndPreservesRequestedGeneration() {
        GenerationService generations = mock(GenerationService.class);
        TeamService teams = mock(TeamService.class);
        AdminTeamController controller = new AdminTeamController(new AdminTeamFacadeService(generations, teams));
        LocalDate today = LocalDate.now();
        Generation current = Generation.of(16, DateRange.of(today, today));
        Generation next = Generation.of(17, DateRange.of(today.plusDays(1), today.plusDays(90)));
        when(generations.getByNumberOrLatest(any())).thenCallRealMethod();
        when(generations.getLatestGeneration()).thenReturn(next);
        when(generations.getByNumberOrThrow(16)).thenReturn(current);
        when(generations.getByNumberOrThrow(17)).thenReturn(next);
        when(teams.findAllTeamsByGeneration(current)).thenReturn(List.of(
            Team.of(CreateTeamVo.of(current, "Spring")), Team.of(CreateTeamVo.of(current, "Node"))));
        when(teams.findAllTeamsByGeneration(next)).thenReturn(List.of(Team.of(CreateTeamVo.of(next, "Server"))));

        assertThat(controller.getTeams(1L, null).getData()).extracting(TeamResponse::getName).containsExactly("Server");
        assertThat(controller.getTeams(1L, 17).getData()).extracting(TeamResponse::getName).containsExactly("Server");
        assertThat(controller.getTeams(1L, 16).getData()).extracting(TeamResponse::getName).containsExactly("Spring", "Node");
    }
}
