package kr.mashup.branding.domain.adminmember.entity;

import java.util.Arrays;
import lombok.Getter;

@Getter
public enum Position {
    MASHUP_LEADER(Team.values()),
    MASHUP_SUBLEADER(Team.values()),

    BRANDING_LEADER(Team.values()),
    BRANDING_SUBLEADER(Team.values()),
    BRANDING_MEMBER(Team.values()),

    SPRING_LEADER(Team.SPRING),
    SPRING_SUBLEADER(Team.SPRING),
    SPRING_HELPER(Team.SPRING),

    NODE_LEADER(Team.NODE),
    NODE_SUBLEADER(Team.NODE),
    NODE_HELPER(Team.NODE),

    SERVER_LEADER(Team.SERVER),
    SERVER_SUBLEADER(Team.SERVER),
    SERVER_HELPER(Team.SERVER),

    iOS_LEADER(Team.iOS),
    iOS_SUBLEADER(Team.iOS),
    iOS_HELPER(Team.iOS),

    ANDROID_LEADER(Team.ANDROID),
    ANDROID_SUBLEADER(Team.ANDROID),
    ANDROID_HELPER(Team.ANDROID),

    WEB_LEADER(Team.WEB),
    WEB_SUBLEADER(Team.WEB),
    WEB_HELPER(Team.WEB),

    DESIGN_LEADER(Team.DESIGN),
    DESIGN_SUBLEADER(Team.DESIGN),
    DESIGN_HELPER(Team.DESIGN);

    private final Team[] authorities;

    Position(Team... authorities) {
        this.authorities = authorities;
    }

    public boolean canReview(String teamName) {
        return Arrays.stream(authorities).anyMatch(team -> team.getName().equals(teamName));
    }

    public boolean isLeaderOrSubLeader() {
        return this.name().endsWith("_LEADER") || this.name().endsWith("_SUBLEADER");
    }

    @Getter
    public enum Team {
        SPRING("Spring"), NODE("Node"), iOS("iOS"),
        ANDROID("Android"), WEB("Web"), DESIGN("Design"), SERVER("Server");

        private final String name;

        Team(String name) {
            this.name = name;
        }
    }
}
