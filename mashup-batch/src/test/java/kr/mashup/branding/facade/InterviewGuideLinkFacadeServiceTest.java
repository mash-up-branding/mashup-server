package kr.mashup.branding.facade;

import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.domain.team.Team;
import kr.mashup.branding.service.application.ApplicationService;
import kr.mashup.branding.service.generation.GenerationService;
import kr.mashup.branding.service.team.TeamService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.*;

class InterviewGuideLinkFacadeServiceTest {
    @Test
    void selectsOnlyServerInRequestedGeneration() {
        ApplicationService applications = mock(ApplicationService.class);
        GenerationService generations = mock(GenerationService.class);
        TeamService teams = mock(TeamService.class);
        Generation generation = mock(Generation.class);
        Team server = mock(Team.class);
        Team web = mock(Team.class);
        when(server.getName()).thenReturn("Server");
        when(server.getTeamId()).thenReturn(42L);
        when(web.getName()).thenReturn("Web");
        when(generations.getByNumberOrThrow(17)).thenReturn(generation);
        when(teams.findAllTeamsByGeneration(generation)).thenReturn(List.of(web, server));

        new InterviewGuideLinkFacadeService(applications, generations, teams).setLink("SERVER", 17, "link");

        verify(applications).updateInterviewGuideLink(List.of(42L), "link");
    }
}
