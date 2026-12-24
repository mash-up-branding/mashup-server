package kr.mashup.branding.ui.team;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.annotations.ApiOperation;
import kr.mashup.branding.facade.team.TeamFacadeService;
import kr.mashup.branding.ui.ApiResponse;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
public class TeamController {
    private final TeamFacadeService teamFacadeService;

    @ApiOperation(value = "팀 목록 조회", notes = "generationNumber를 생략하면 등록된 기수 중 번호가 가장 큰 기수의 팀을 조회합니다. 활동 기간과는 무관합니다.")
    @GetMapping
    public ApiResponse<List<TeamResponse>> getTeams(
        @RequestParam(required = false) Integer generationNumber
    ) {

        final List<TeamResponse> responses = teamFacadeService.getTeams(generationNumber);

        return ApiResponse.success(responses);
    }
}
