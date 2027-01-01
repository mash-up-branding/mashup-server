package kr.mashup.branding.service.application;

import kr.mashup.branding.domain.adminmember.entity.AdminMember;
import kr.mashup.branding.domain.adminmember.entity.Position;
import kr.mashup.branding.domain.applicant.Applicant;
import kr.mashup.branding.domain.application.*;
import kr.mashup.branding.domain.application.form.ApplicationForm;
import kr.mashup.branding.domain.application.form.Question;
import kr.mashup.branding.domain.application.form.QuestionRequestVo;
import kr.mashup.branding.domain.application.result.ApplicationScreeningStatus;
import kr.mashup.branding.domain.application.result.UpdateApplicationResultVo;
import kr.mashup.branding.domain.exception.ForbiddenException;
import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.domain.team.CreateTeamVo;
import kr.mashup.branding.domain.team.Team;
import kr.mashup.branding.repository.application.ApplicationRepository;
import kr.mashup.branding.util.DateRange;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServerApplicationTest {
    @Mock private ApplicationRepository repository;
    @Mock private ApplicationScheduleValidator validator;
    @InjectMocks private ApplicationService service;

    private ApplicationForm form(int number, String teamName) {
        LocalDate today = LocalDate.now();
        Generation generation = Generation.of(number, DateRange.of(today, today.plusDays(90)));
        Team team = Team.of(CreateTeamVo.of(generation, teamName));
        return ApplicationForm.of(team, "지원서");
    }

    @Test
    void createsAndSubmitsServerApplication() {
        Applicant applicant = Applicant.of("test@example.com", "applicant");
        ApplicationForm form = form(17, "Server");
        Question question = Question.of(form, QuestionRequestVo.of("지원 동기", null, null, true, null));
        ReflectionTestUtils.setField(question, "questionId", 2L);
        form.addQuestions(List.of(question));
        when(repository.save(any(Application.class))).thenAnswer(call -> call.getArgument(0));
        Application application = service.create(1L, applicant, form);
        ReflectionTestUtils.setField(application.getAnswers().get(0), "answerId", 3L);
        when(repository.findByApplicationAndApplicant(4L, 1L)).thenReturn(Optional.of(application));

        service.submit(1L, 4L, ApplicationSubmitRequestVo.of("지원자", "010-0000-0000",
            LocalDate.of(2000, 1, 1), "매쉬업", "서울", List.of(AnswerRequestVo.of(3L, 2L, "지원합니다")), true));

        assertThat(application.isSubmitted()).isTrue();
        assertThat(application.getApplicationForm().getTeam().getName()).isEqualTo("Server");
        verify(validator, times(2)).validate(eq(form.getTeam().getGeneration()), any());
    }

    @ParameterizedTest
    @CsvSource({"SERVER_LEADER,17,Server", "SERVER_SUBLEADER,17,Server", "SERVER_HELPER,17,Server",
        "MASHUP_LEADER,17,Server",
        "BRANDING_MEMBER,17,Server", "SPRING_LEADER,16,Spring", "NODE_SUBLEADER,16,Node"})
    void canReviewAuthorizedTeam(Position position, int number, String team) {
        AdminMember admin = AdminMember.of("reviewer", "", position);
        Application application = Application.of(mock(Applicant.class), form(number, team));
        when(repository.findById(1L)).thenReturn(Optional.of(application));

        assertThat(service.getApplicationFromAdmin(admin, 1L)).isSameAs(application);
        service.updateResult(admin, UpdateApplicationResultVo.screeningFailed(1L));
        assertThat(application.getApplicationResult().getScreeningStatus()).isEqualTo(ApplicationScreeningStatus.FAILED);
    }

    @ParameterizedTest
    @CsvSource({"SPRING_LEADER,17,Server", "NODE_SUBLEADER,17,Server", "WEB_HELPER,17,Server",
        "SERVER_LEADER,16,Spring", "SERVER_HELPER,16,Node", "SERVER_SUBLEADER,17,iOS"})
    void rejectsOtherTeamDetailsAndReview(Position position, int number, String team) {
        AdminMember admin = AdminMember.of("other", "", position);
        Application application = Application.of(mock(Applicant.class), form(number, team));
        when(repository.findById(1L)).thenReturn(Optional.of(application));

        assertThatThrownBy(() -> service.getApplicationFromAdmin(admin, 1L)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.updateResult(admin, UpdateApplicationResultVo.screeningFailed(1L)))
            .isInstanceOf(ForbiddenException.class);
    }
}
