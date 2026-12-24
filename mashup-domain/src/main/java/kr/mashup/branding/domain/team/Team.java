package kr.mashup.branding.domain.team;

import java.time.LocalDateTime;

import javax.persistence.Entity;
import javax.persistence.EntityListeners;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;

import kr.mashup.branding.domain.ResultCode;
import kr.mashup.branding.domain.exception.BadRequestException;
import kr.mashup.branding.domain.generation.Generation;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Entity
@Getter
@ToString(of = {"teamId", "name", "createdBy", "createdAt", "updatedBy", "updatedAt", "generation"})
@EqualsAndHashCode(of = "teamId")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class Team {
    private static final int SERVER_FIRST_GENERATION = 17;

    @Id
    @GeneratedValue
    private Long teamId;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "generation_id")
    private Generation generation;

    private String name;

    @CreatedBy
    private String createdBy;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedBy
    private String updatedBy;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    public static boolean isServerGeneration(Generation generation) {
        return generation.getNumber() >= SERVER_FIRST_GENERATION;
    }

    public static Team of(CreateTeamVo createTeamVo) {
        Generation generation = createTeamVo.getGeneration();
        String name = createTeamVo.getName();
        if (generation == null || name == null || name.isBlank()) {
            throw new BadRequestException();
        }

        // 권한 검사에 사용하는 팀명으로 대소문자 통일
        String trimmed = name.strip();
        boolean merged = isServerGeneration(generation);
        if ("Server".equalsIgnoreCase(trimmed)) {
            if (!merged) {
                throw new BadRequestException(ResultCode.BAD_REQUEST, "Server 팀은 17기부터 등록할 수 있습니다.");
            }
            name = "Server";
        } else if ("Spring".equalsIgnoreCase(trimmed) || "Node".equalsIgnoreCase(trimmed)) {
            if (merged) {
                throw new BadRequestException(ResultCode.BAD_REQUEST, "17기부터는 Server 팀으로 등록해 주세요.");
            }
            name = "Spring".equalsIgnoreCase(trimmed) ? "Spring" : "Node";
        }
        return new Team(generation, name);
    }

    private Team(Generation generation, String name) {
        this.generation = generation;
        this.name = name;
    }
}
