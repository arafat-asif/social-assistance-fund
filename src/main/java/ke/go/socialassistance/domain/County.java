package ke.go.socialassistance.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "counties")
public class County {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    protected County() {
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
