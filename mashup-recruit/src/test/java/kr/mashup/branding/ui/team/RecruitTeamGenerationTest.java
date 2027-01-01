package kr.mashup.branding.ui.team;

import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.domain.team.CreateTeamVo;
import kr.mashup.branding.domain.team.Team;
import kr.mashup.branding.facade.team.TeamFacadeService;
import kr.mashup.branding.repository.team.TeamRepository;
import kr.mashup.branding.service.generation.GenerationService;
import kr.mashup.branding.service.team.TeamService;
import kr.mashup.branding.util.DateRange;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class RecruitTeamGenerationTest {
    @Test
    void exposesOnlyTeamsForTheRequestedGeneration() {
        GenerationService generations = mock(GenerationService.class);
        TeamRepository teams = mock(TeamRepository.class);
        TeamController controller = new TeamController(new TeamFacadeService(generations, new TeamService(teams)));
        LocalDate today = LocalDate.now();
        Generation current = Generation.of(16, DateRange.of(today, today));
        Generation next = Generation.of(17, DateRange.of(today.plusDays(1), today.plusDays(90)));
        when(generations.getByNumberOrLatest(any())).thenCallRealMethod();
        when(generations.getLatestGeneration()).thenReturn(next);
        when(generations.getByNumberOrThrow(16)).thenReturn(current);
        when(generations.getByNumberOrThrow(17)).thenReturn(next);
        when(teams.findByGeneration(current)).thenReturn(List.of(
            Team.of(CreateTeamVo.of(current, "Spring")), Team.of(CreateTeamVo.of(current, "Node"))));
        when(teams.findByGeneration(next)).thenReturn(List.of(Team.of(CreateTeamVo.of(next, "Server"))));

        assertThat(controller.getTeams(null).getData()).extracting(TeamResponse::getName).containsExactly("Server");
        assertThat(controller.getTeams(17).getData()).extracting(TeamResponse::getName).containsExactly("Server");
        assertThat(controller.getTeams(16).getData()).extracting(TeamResponse::getName).containsExactly("Spring", "Node");
    }
}
