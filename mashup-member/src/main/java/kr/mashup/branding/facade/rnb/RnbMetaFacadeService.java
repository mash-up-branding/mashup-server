package kr.mashup.branding.facade.rnb;


import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.domain.generation.exception.GenerationNotFoundException;
import kr.mashup.branding.domain.member.Member;
import kr.mashup.branding.domain.member.MemberGeneration;
import kr.mashup.branding.domain.rnb.RnbMeta;
import kr.mashup.branding.domain.rnb.RnbPolicy;
import kr.mashup.branding.service.generation.GenerationService;
import kr.mashup.branding.service.member.MemberService;
import kr.mashup.branding.service.rnb.RnbMetaService;
import kr.mashup.branding.ui.rnb.response.RnbMetaResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RnbMetaFacadeService {
    private final GenerationService generationService;
    private final MemberService memberService;
    private final RnbMetaService rnbMetaService;

    @Transactional(readOnly = true)
    public RnbMetaResponse getRnbMetaData(final Long memberId){

        final Member member = memberService.findMemberById(memberId);

        final Generation latestGenerationOfMember =
                memberService.findMemberGenerationByMember(member)
                        .stream()
                        .map(MemberGeneration::getGeneration)
                        .max(Comparator.comparing(Generation::getNumber))
                        .orElseThrow(GenerationNotFoundException::new);

        // 다음 기수 모집이 시작돼도 메뉴는 현재 활동 기수 기준으로 조회
        final RnbPolicy appliedPolicy = generationService.getAllActiveInAt(LocalDate.now()).stream()
                .max(Comparator.comparingInt(Generation::getNumber))
                .map(current -> rnbMetaService.getAppliedPolicyGeneration(current, latestGenerationOfMember))
                .orElse(RnbPolicy.ELSE);

        final List<String> menus = rnbMetaService.findAllByPolicyWithAll(appliedPolicy)
                .stream()
                .sorted(Comparator.comparing(RnbMeta::getMenuOrder))
                .map(RnbMeta::getMenuName)
                .collect(Collectors.toList());

        return RnbMetaResponse.of(menus);
    }
}
