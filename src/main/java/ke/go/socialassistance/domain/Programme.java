package ke.go.socialassistance.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "programmes", uniqueConstraints = @UniqueConstraint(name = "uk_programme_code", columnNames = "code"))
public class Programme {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(nullable = false, length = 30)
    private String code;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false)
    private boolean active = true;

    protected Programme() {
    }

    public Integer getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
