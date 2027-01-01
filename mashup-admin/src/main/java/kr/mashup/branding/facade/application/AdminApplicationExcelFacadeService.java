package kr.mashup.branding.facade.application;


import kr.mashup.branding.domain.ResultCode;
import kr.mashup.branding.domain.adminmember.entity.AdminMember;
import kr.mashup.branding.domain.adminmember.entity.Position;
import kr.mashup.branding.domain.applicant.Applicant;
import kr.mashup.branding.domain.application.Answer;
import kr.mashup.branding.domain.application.Application;
import kr.mashup.branding.domain.application.ApplicationQueryVo;
import kr.mashup.branding.domain.application.ApplicationStatus;
import kr.mashup.branding.domain.application.form.Question;
import kr.mashup.branding.domain.exception.UnauthorizedException;
import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.domain.team.Team;
import kr.mashup.branding.service.adminmember.AdminMemberService;
import kr.mashup.branding.service.application.ApplicationService;
import kr.mashup.branding.service.generation.GenerationService;
import kr.mashup.branding.service.team.TeamService;
import kr.mashup.branding.util.CsvGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminApplicationExcelFacadeService {

    private final AdminMemberService adminMemberService;
    private final ApplicationService applicationService;
    private final GenerationService generationService;
    private final TeamService teamService;

    @Transactional(readOnly = true)
    public ByteArrayResource generateCsv(Long adminMemberId, Long teamId) {
        List<Application> applications = getApplicationsByTeam(adminMemberId, teamId);

        if (applications.isEmpty()) {
            throw new IllegalArgumentException("No applications found");
        }

        List<Question> questions = getSortedQuestions(applications.get(0));
        List<String> headers = getHeaders(questions);

        return CsvGenerator.generate(
            headers,
            applications,
            application -> getRowData(application, questions)
        );
    }

    private List<Application> getApplicationsByTeam(Long adminMemberId, Long teamId) {
        AdminMember adminMember = adminMemberService.getByAdminMemberId(adminMemberId);
        Team teamEntity = teamId == null ? getDefaultTeam(adminMember) : teamService.getTeam(teamId);
        if (!adminMember.getPosition().canReview(teamEntity.getName())) {
            throw new UnauthorizedException(ResultCode.ADMIN_MEMBER_NO_ACCESS_TEAM);
        }
        Generation generation = teamEntity.getGeneration();

        return applicationService.getApplications(
                adminMember.getAdminMemberId(),
                generation,
                ApplicationQueryVo.of(null, teamEntity.getTeamId(), null, null, null, null, PageRequest.of(0, Integer.MAX_VALUE, Sort.by(Sort.Direction.DESC, "submittedAt")))
            ).getContent()
            .stream()
            .filter(application -> application.getStatus() == ApplicationStatus.SUBMITTED)
            .sorted(Comparator.comparing(Application::getSubmittedAt))
            .collect(Collectors.toList());
    }

    private Team getDefaultTeam(AdminMember adminMember) {
        Generation generation = generationService.getLatestGeneration();
        Position.Team[] authorities = adminMember.getPosition().getAuthorities();
        // 전체 권한이면 16기까지 Spring, 17기부터 Server를 기본으로 사용
        Position.Team target = authorities.length == 1 ? authorities[0]
            : (Team.isServerGeneration(generation) ? Position.Team.SERVER : Position.Team.SPRING);
        return teamService.findAllTeamsByGeneration(generation).stream()
            .filter(team -> target.getName().equals(team.getName()))
            .findFirst()
            .orElseThrow(() -> new UnauthorizedException(ResultCode.ADMIN_MEMBER_NO_ACCESS_TEAM));
    }

    private List<Question> getSortedQuestions(Application application) {
        return application.getApplicationForm()
            .getQuestions()
            .stream()
            .sorted(Comparator.comparing(Question::getQuestionId))
            .collect(Collectors.toList());
    }

    private List<String> getHeaders(List<Question> questions) {
        List<String> headers = new ArrayList<>();
        headers.add("이름");
        headers.add("소속");
        headers.add("거주지");
        headers.addAll(questions.stream()
            .map(Question::getContent)
            .collect(Collectors.toList()));
        return headers;
    }

    private List<String> getRowData(Application application, List<Question> questions) {
        List<String> rowData = new ArrayList<>();
        Applicant applicant = application.getApplicant();

        // 기본 정보
        rowData.add(applicant.getName());
        rowData.add(applicant.getDepartment());
        rowData.add(applicant.getResidence());

        // 답변 매핑
        Map<Long, String> answerMap = application.getAnswers().stream()
            .collect(Collectors.toMap(
                answer -> answer.getQuestion().getQuestionId(),
                Answer::getContent
            ));

        // 질문 순서대로 답변 추가
        questions.forEach(question ->
            rowData.add(answerMap.getOrDefault(question.getQuestionId(), ""))
        );

        return rowData;
    }
}
