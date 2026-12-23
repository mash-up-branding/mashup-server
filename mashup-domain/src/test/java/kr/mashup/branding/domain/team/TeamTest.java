package kr.mashup.branding.domain.team;

import kr.mashup.branding.domain.exception.BadRequestException;
import kr.mashup.branding.domain.generation.Generation;
import kr.mashup.branding.util.DateRange;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamTest {
    private CreateTeamVo request(int number, String name) {
        LocalDate today = LocalDate.now();
        return CreateTeamVo.of(Generation.of(number, DateRange.of(today, today)), name);
    }

    @ParameterizedTest
    @CsvSource({"16,Spring,Spring", "16,Node,Node", "17,SERVER,Server", "18,Server,Server",
        "17,iOS,iOS", "17,Design,Design", "17,Android,Android", "17,Web,Web"})
    void createsTeamForRequestedGeneration(int number, String name, String expected) {
        assertThat(Team.of(request(number, name)).getName()).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"16,Server", "15,server", "17,Spring", "17,' NODE '", "18,Node"})
    void rejectsIncompatibleNewTeam(int number, String name) {
        assertThatThrownBy(() -> Team.of(request(number, name))).isInstanceOf(BadRequestException.class);
    }
}
