package kr.mashup.branding.ui.team;

import java.util.List;

import io.swagger.annotations.ApiOperation;
import kr.mashup.branding.ui.team.vo.CreateTeamRequest;
import kr.mashup.branding.ui.team.vo.TeamResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import kr.mashup.branding.facade.team.AdminTeamFacadeService;
import kr.mashup.branding.ui.ApiResponse;
import lombok.RequiredArgsConstructor;
import springfox.documentation.annotations.ApiIgnore;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
public class AdminTeamController {
    private final AdminTeamFacadeService adminTeamFacadeService;

    @ApiOperation(value = "팀 목록 조회", notes = "generationNumber를 생략하면 등록된 기수 중 번호가 가장 큰 기수의 팀을 조회합니다. 활동 기간과는 무관합니다.")
    @GetMapping
    public ApiResponse<List<TeamResponse>> getTeams(
        @ApiIgnore @ModelAttribute("adminMemberId") Long adminMemberId,
        @RequestParam(required = false) Integer generationNumber
    ) {

        final List<TeamResponse> responses
            = adminTeamFacadeService.getTeams(adminMemberId, generationNumber);

        return ApiResponse.success(responses);
    }

    @PostMapping
    public ApiResponse<TeamResponse> create(
        @ApiIgnore @ModelAttribute("adminMemberId") Long adminMemberId,
        @RequestBody CreateTeamRequest createTeamRequest
    ) {

        final TeamResponse response
            =  adminTeamFacadeService.create(adminMemberId, createTeamRequest);

        return ApiResponse.success(response);
    }
}
